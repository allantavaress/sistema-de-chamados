from database.conexao import criar_banco
from database.usuario import cadastrar_usuario, fazer_login
from database.chamado import abrir_chamado, listar_chamados, atualizar_status


# Garante que o banco exista antes de iniciar
criar_banco()

def menu_cliente(usuario):
    id_cliente, nome, _, _ = usuario
    while True:
        print(f"\n--- PAINEL DO CLIENTE ({nome}) ---")
        print("1. Abrir Novo Chamado")
        print("2. Ver Meus Chamados")
        print("3. Sair / Logoff")
        
        opcao = input("Escolha uma opção: ")

        if opcao == "1":
            titulo = input("Título do problema: ")
            descricao = input("Descrição detalhada: ")
            prioridade = input("Prioridade (Baixa, Média, Alta): ")
            abrir_chamado(titulo, descricao, prioridade, id_cliente)

        elif opcao == "2":
            chamados = listar_chamados(id_usuario=id_cliente, tipo_usuario="Cliente")
            print("\n📋 SEUS CHAMADOS:")
            if not chamados:
                print("Nenhum chamado encontrado.")
            for c in chamados:
                print(f"ID: #{c[0]} | Título: {c[1]} | Status: {c[2]} | Prioridade: {c[3]}")

        elif opcao == "3":
            print("Saindo da conta de cliente...")
            break
        else:
            print("Opção inválida!")


def menu_tecnico(usuario):
    id_tecnico, nome, _, _ = usuario
    while True:
        print(f"\n--- PAINEL DO TÉCNICO ({nome}) ---")
        print("1. Ver Todos os Chamados")
        print("2. Mudar Status de um Chamado")
        print("3. Sair / Logoff")
        
        opcao = input("Escolha uma opção: ")

        if opcao == "1":
            chamados = listar_chamados(id_usuario=id_tecnico, tipo_usuario="Técnico")
            print("\n📋 TODOS OS CHAMADOS DO SISTEMA:")
            if not chamados:
                print("Nenhum chamado encontrado.")
            for c in chamados:
                print(f"ID: #{c[0]} | Título: {c[1]} | Status: {c[2]} | Prioridade: {c[3]}")

        elif opcao == "2":
            id_chamado = input("Digite o ID do chamado que deseja atualizar: ")
            print("\nNovos status possíveis: [1] Em Andamento | [2] Aguardando Resposta | [3] Resolvido")
            st = input("Opção de status: ")
            
            mapa_status = {"1": "Em Andamento", "2": "Aguardando Resposta", "3": "Resolvido"}
            if st in mapa_status:
                atualizar_status(id_chamado, mapa_status[st], id_tecnico)
            else:
                print("Status inválido!")

        elif opcao == "3":
            print("Saindo da conta de técnico...")
            break
        else:
            print("Opção inválida!")


def sistema_principal():
    while True:
        print("\n==================================")
        print("    SISTEMA DE CHAMADOS DE TI     ")
        print("==================================")
        print("1. Fazer Login")
        print("2. Cadastrar Novo Usuário")
        print("3. Fechar Sistema")

        opcao = input("Escolha uma opção: ")

        if opcao == "1":
            email = input("E-mail: ")
            senha = input("Senha: ")
            usuario = fazer_login(email, senha)

            if usuario:
                tipo = usuario[3]
                if tipo == "Cliente":
                    menu_cliente(usuario)
                elif tipo == "Técnico":
                    menu_tecnico(usuario)

        elif opcao == "2":
            nome = input("Nome completo: ")
            email = input("E-mail: ")
            senha = input("Senha: ")
            print("Tipo de conta: [1] Cliente | [2] Técnico")
            tipo_input = input("Opção: ")
            tipo = "Técnico" if tipo_input == "2" else "Cliente"
            cadastrar_usuario(nome, email, senha, tipo)

        elif opcao == "3":
            print("Encerrando o sistema... Até mais!")
            break
        else:
            print("Opção inválida!")


if __name__ == "__main__":
    sistema_principal()