package br.com.chamados;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/**
 * Testes de ponta a ponta da API contra um PostgreSQL real (embutido), passando por segurança,
 * validação, regras de negócio e migrações do Flyway.
 */
@SpringBootTest(properties = {
        "app.jwt.secret=segredo-de-teste-com-mais-de-32-caracteres!!",
        "app.admin.cpf=52998224725",
        "app.admin.senha=Admin1234",
        "app.seguranca.login-max-tentativas=3"
})
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
class ApiIntegracaoTest {

    private static final String ADMIN_CPF = "52998224725";
    private static final String ADMIN_SENHA = "Admin1234";

    @Autowired
    MockMvc mvc;

    // ---------------- Autenticação ----------------

    @Nested
    class Autenticacao {

        @Test
        void cadastroPublicoSempreCriaCliente_mesmoSeTentarEnviarPerfil() throws Exception {
            String cpf = cpfAleatorio();
            mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                    {"nome":"Maria Teste","cpf":"%s","senha":"Senha123","perfil":"ADMIN"}""".formatted(cpf)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.token").isNotEmpty())
                    .andExpect(jsonPath("$.usuario.perfil").value("CLIENTE"));
        }

        @Test
        void cadastroValidaCpfESenha() throws Exception {
            mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                    {"nome":"Maria","cpf":"12345678900","senha":"curta"}"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros.cpf").value("CPF inválido"))
                    .andExpect(jsonPath("$.erros.senha").exists());
        }

        @Test
        void cpfDuplicadoRetornaConflito() throws Exception {
            String cpf = cpfAleatorio();
            registrar("Primeiro", cpf);
            mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                    {"nome":"Segundo","cpf":"%s","senha":"Senha123"}""".formatted(cpf)))
                    .andExpect(status().isConflict());
        }

        @Test
        void loginAceitaCpfComMascara() throws Exception {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                    {"cpf":"529.982.247-25","senha":"%s"}""".formatted(ADMIN_SENHA)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.usuario.perfil").value("ADMIN"));
        }

        @Test
        void bloqueiaLoginAposVariasFalhas() throws Exception {
            String cpf = cpfAleatorio();
            registrar("Vítima", cpf);
            for (int i = 0; i < 3; i++) {
                login(cpf, "SenhaErrada1").andExpect(status().isUnauthorized());
            }
            // Mesmo com a senha certa, fica bloqueado
            login(cpf, "Senha123").andExpect(status().isTooManyRequests());
        }

        @Test
        void requisicaoSemTokenRetorna401EmJson() throws Exception {
            mvc.perform(get("/api/chamados"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").exists());
        }

        @Test
        void tokenInvalidoRetorna401() throws Exception {
            mvc.perform(get("/api/chamados").header("Authorization", "Bearer abc.def.ghi"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void alterarSenhaExigeSenhaAtualCorreta() throws Exception {
            String cpf = cpfAleatorio();
            String token = registrar("Troca Senha", cpf);
            mvc.perform(autenticado(put("/api/auth/senha"), token).content("""
                    {"senhaAtual":"errada","novaSenha":"NovaSenha9"}"""))
                    .andExpect(status().isUnprocessableContent());
            mvc.perform(autenticado(put("/api/auth/senha"), token).content("""
                    {"senhaAtual":"Senha123","novaSenha":"NovaSenha9"}"""))
                    .andExpect(status().isNoContent());
            login(cpf, "NovaSenha9").andExpect(status().isOk());
        }
    }

    // ---------------- Chamados ----------------

    @Nested
    class Chamados {

        @Test
        void fluxoCompletoDoChamado() throws Exception {
            String cliente = registrar("Cliente Fluxo", cpfAleatorio());
            String tecnico = criarTecnico();

            long id = abrirChamado(cliente, "Notebook não carrega");

            // Cliente vê ações de solicitante: só cancelar
            mvc.perform(autenticado(get("/api/chamados/" + id), cliente))
                    .andExpect(jsonPath("$.status").value("ABERTO"))
                    .andExpect(jsonPath("$.acoes.transicoes", containsInAnyOrder("CANCELADO")))
                    .andExpect(jsonPath("$.acoes.assumir").value(false));

            // Técnico assume -> EM_ANDAMENTO e vira responsável
            mvc.perform(autenticado(post("/api/chamados/" + id + "/assumir"), tecnico))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
                    .andExpect(jsonPath("$.tecnico.nome").value("Técnico Teste"));

            // Técnico pede informação ao cliente
            transicao(tecnico, id, "AGUARDANDO_CLIENTE", "Qual o modelo do carregador?")
                    .andExpect(jsonPath("$.status").value("AGUARDANDO_CLIENTE"));

            // Resposta do cliente devolve para EM_ANDAMENTO automaticamente
            mvc.perform(autenticado(post("/api/chamados/" + id + "/comentarios"), cliente).content("""
                    {"texto":"É o carregador original de 65W."}"""))
                    .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

            // Resolver sem descrever a solução é recusado
            transicao(tecnico, id, "RESOLVIDO", "").andExpect(status().isUnprocessableContent());
            transicao(tecnico, id, "RESOLVIDO", "Carregador substituído.")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("RESOLVIDO"))
                    .andExpect(jsonPath("$.resolvidoEm").isNotEmpty());

            // Cliente confirma
            transicao(cliente, id, "FECHADO", null)
                    .andExpect(jsonPath("$.status").value("FECHADO"))
                    .andExpect(jsonPath("$.acoes.comentar").value(false));

            // Chamado fechado não aceita comentários
            mvc.perform(autenticado(post("/api/chamados/" + id + "/comentarios"), cliente).content("""
                    {"texto":"Mais uma coisa"}"""))
                    .andExpect(status().isUnprocessableContent());

            // Histórico registra tudo
            mvc.perform(autenticado(get("/api/chamados/" + id), tecnico))
                    .andExpect(jsonPath("$.historico[0].tipo").value("CRIADO"))
                    .andExpect(jsonPath("$.historico[*].valorNovo", hasItem("FECHADO")));
        }

        @Test
        void clienteNaoPodeFazerTransicaoDeTecnico() throws Exception {
            String cliente = registrar("Cliente Esperto", cpfAleatorio());
            long id = abrirChamado(cliente, "Quero resolver eu mesmo");
            transicao(cliente, id, "RESOLVIDO", "Resolvi").andExpect(status().isUnprocessableContent());
            mvc.perform(autenticado(post("/api/chamados/" + id + "/assumir"), cliente))
                    .andExpect(status().isForbidden());
        }

        @Test
        void clienteNaoEnxergaChamadoDeOutroCliente() throws Exception {
            String dono = registrar("Dono", cpfAleatorio());
            String intruso = registrar("Intruso", cpfAleatorio());
            long id = abrirChamado(dono, "Chamado privado");

            mvc.perform(autenticado(get("/api/chamados/" + id), intruso)).andExpect(status().isNotFound());
            mvc.perform(autenticado(post("/api/chamados/" + id + "/comentarios"), intruso).content("""
                    {"texto":"bisbilhotando"}""")).andExpect(status().isNotFound());
            mvc.perform(autenticado(get("/api/chamados"), intruso))
                    .andExpect(jsonPath("$.itens[*].id", not(hasItem((int) id))));
        }

        @Test
        void notaInternaSoAparaceParaEquipe() throws Exception {
            String cliente = registrar("Cliente Nota", cpfAleatorio());
            String tecnico = criarTecnico();
            long id = abrirChamado(cliente, "Problema com e-mail");

            mvc.perform(autenticado(post("/api/chamados/" + id + "/comentarios"), tecnico).content("""
                    {"texto":"Senha do usuário expirada","interno":true}""")).andExpect(status().isOk());

            mvc.perform(autenticado(get("/api/chamados/" + id), tecnico))
                    .andExpect(jsonPath("$.comentarios", hasSize(1)));
            mvc.perform(autenticado(get("/api/chamados/" + id), cliente))
                    .andExpect(jsonPath("$.comentarios", hasSize(0)));

            // Cliente não pode criar nota interna
            mvc.perform(autenticado(post("/api/chamados/" + id + "/comentarios"), cliente).content("""
                    {"texto":"tentando","interno":true}""")).andExpect(status().isForbidden());
        }

        @Test
        void validaCamposDoNovoChamado() throws Exception {
            String cliente = registrar("Cliente Validação", cpfAleatorio());
            mvc.perform(autenticado(post("/api/chamados"), cliente).content("""
                    {"titulo":"","descricao":"curta"}"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros.titulo").exists())
                    .andExpect(jsonPath("$.erros.descricao").exists())
                    .andExpect(jsonPath("$.erros.prioridade").exists());
        }

        @Test
        void alterarPrioridadeRecalculaPrazo() throws Exception {
            String cliente = registrar("Cliente Prioridade", cpfAleatorio());
            String tecnico = criarTecnico();
            long id = abrirChamado(cliente, "Servidor fora do ar");
            String antes = JsonPath.read(corpo(autenticado(get("/api/chamados/" + id), tecnico)), "$.prazoResolucao");

            String depois = JsonPath.read(corpo(autenticado(put("/api/chamados/" + id + "/prioridade"), tecnico)
                    .content("{\"prioridade\":\"CRITICA\"}")), "$.prazoResolucao");
            assertThat(Instant.parse(depois)).isBefore(Instant.parse(antes));
        }

        @Test
        void filtraPorStatusEBusca() throws Exception {
            String cliente = registrar("Cliente Filtro", cpfAleatorio());
            abrirChamado(cliente, "Teclado com defeito XYZ");
            abrirChamado(cliente, "Mouse parou de funcionar");

            mvc.perform(autenticado(get("/api/chamados").param("busca", "xyz"), cliente))
                    .andExpect(jsonPath("$.totalItens").value(1))
                    .andExpect(jsonPath("$.itens[0].titulo").value("Teclado com defeito XYZ"));
            mvc.perform(autenticado(get("/api/chamados").param("status", "RESOLVIDO"), cliente))
                    .andExpect(jsonPath("$.totalItens").value(0));
        }

        @Test
        void painelDoClienteContaSoOsProprios() throws Exception {
            String cliente = registrar("Cliente Painel", cpfAleatorio());
            abrirChamado(cliente, "Primeiro chamado do painel");
            mvc.perform(autenticado(get("/api/dashboard"), cliente))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.ativos").value(1))
                    .andExpect(jsonPath("$.porStatus.ABERTO").value(1))
                    .andExpect(jsonPath("$.atribuidosAMim").doesNotExist());
        }
    }

    // ---------------- Usuários ----------------

    @Nested
    class Usuarios {

        @Test
        void somenteAdminGerenciaUsuarios() throws Exception {
            String cliente = registrar("Cliente Comum", cpfAleatorio());
            mvc.perform(autenticado(get("/api/usuarios"), cliente)).andExpect(status().isForbidden());
            mvc.perform(autenticado(get("/api/usuarios"), loginAdmin())).andExpect(status().isOk());
        }

        @Test
        void adminNaoPodeSeDesativar() throws Exception {
            String admin = loginAdmin();
            Number meuId = JsonPath.read(corpo(autenticado(get("/api/auth/eu"), admin)), "$.id");
            mvc.perform(autenticado(patch("/api/usuarios/" + meuId), admin).content("{\"ativo\":false}"))
                    .andExpect(status().isUnprocessableContent());
        }

        @Test
        void usuarioDesativadoPerdeAcessoNaHora() throws Exception {
            String cpf = cpfAleatorio();
            String token = registrar("Será Desativado", cpf);
            Number id = JsonPath.read(corpo(autenticado(get("/api/auth/eu"), token)), "$.id");

            mvc.perform(autenticado(patch("/api/usuarios/" + id), loginAdmin()).content("{\"ativo\":false}"))
                    .andExpect(jsonPath("$.ativo").value(false));

            mvc.perform(autenticado(get("/api/chamados"), token)).andExpect(status().isUnauthorized());
            login(cpf, "Senha123").andExpect(status().isForbidden());
        }
    }

    // ---------------- Auxiliares ----------------

    private String registrar(String nome, String cpf) throws Exception {
        String json = mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"%s","cpf":"%s","senha":"Senha123"}""".formatted(nome, cpf)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private ResultActions login(String cpf, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"cpf":"%s","senha":"%s"}""".formatted(cpf, senha)));
    }

    private String loginAdmin() throws Exception {
        return JsonPath.read(login(ADMIN_CPF, ADMIN_SENHA).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private String criarTecnico() throws Exception {
        String cpf = cpfAleatorio();
        mvc.perform(autenticado(post("/api/usuarios"), loginAdmin()).content("""
                {"nome":"Técnico Teste","cpf":"%s","senha":"Senha123","perfil":"TECNICO"}""".formatted(cpf)))
                .andExpect(status().isCreated());
        return JsonPath.read(login(cpf, "Senha123").andReturn().getResponse().getContentAsString(), "$.token");
    }

    private long abrirChamado(String token, String titulo) throws Exception {
        String json = mvc.perform(autenticado(post("/api/chamados"), token).content("""
                {"titulo":"%s","descricao":"Descrição detalhada do problema.","prioridade":"MEDIA","categoria":"HARDWARE"}"""
                .formatted(titulo)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions transicao(String token, long id, String status, String comentario) throws Exception {
        String corpo = comentario == null ? "{\"status\":\"%s\"}".formatted(status)
                : "{\"status\":\"%s\",\"comentario\":\"%s\"}".formatted(status, comentario);
        return mvc.perform(autenticado(post("/api/chamados/" + id + "/transicoes"), token).content(corpo));
    }

    private String corpo(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    /** Gera um CPF válido aleatório, para os testes não colidirem entre si. */
    private static String cpfAleatorio() {
        int[] d = new int[11];
        for (int i = 0; i < 9; i++) {
            d[i] = ThreadLocalRandom.current().nextInt(10);
        }
        d[9] = digito(d, 9);
        d[10] = digito(d, 10);
        StringBuilder sb = new StringBuilder();
        for (int x : d) {
            sb.append(x);
        }
        return sb.toString();
    }

    private static int digito(int[] d, int n) {
        int soma = 0;
        for (int i = 0; i < n; i++) {
            soma += d[i] * (n + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
