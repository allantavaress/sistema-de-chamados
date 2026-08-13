from datetime import timedelta
from flask import Flask, render_template, request, redirect, session, flash
from flask import Flask, render_template, request, redirect, session
from database.conexao import criar_banco
from database.usuario import cadastrar_usuario, fazer_login
from database.chamado import (
    abrir_chamado,
    listar_chamados,
    atualizar_status,
    adicionar_comentario,
    listar_comentarios
)

app = Flask(__name__)
app.secret_key = "chave_secreta_super_segura"

app.config['SESSION_PERMANENT'] = False
app.config['PERMANENT_SESSION_LIFETIME'] = timedelta(minutes=5)

# Garante a criação do banco e das tabelas
criar_banco()

@app.route("/")
def index():
    usuario = session.get("usuario")
    chamados = []
    comentarios_por_chamado = {}
    
    # Pega o filtro selecionado na URL (ex: /?status=Aberto)
    status_filtro = request.args.get("status", "Todos")
    
    if usuario:
        chamados = listar_chamados(
            id_usuario=usuario[0], 
            tipo_usuario=usuario[3], 
            status_filtro=status_filtro
        )
        for c in chamados:
            comentarios_por_chamado[c[0]] = listar_comentarios(c[0])
            
    return render_template(
        "index.html", 
        usuario=usuario, 
        chamados=chamados, 
        comentarios=comentarios_por_chamado,
        status_atual=status_filtro
    )

@app.route("/login", methods=["POST"])
def login():
    cpf = request.form["cpf"]
    senha = request.form["senha"]
    
    usuario = fazer_login(cpf, senha)
    if usuario:
        session.permanent = True  # <--- Ativa o limite de tempo definido no PERMANENT_SESSION_LIFETIME
        session["usuario"] = usuario
        flash(f"Bem-vindo de volta, {usuario[1]}!", "sucesso")
    else:
        flash("CPF ou senha incorretos!", "erro")
    return redirect("/")

@app.route("/cadastrar", methods=["POST"])
def cadastrar():
    nome = request.form["nome"]
    cpf = request.form["cpf"]
    senha = request.form["senha"]
    tipo = request.form["tipo"]
    
    sucesso = cadastrar_usuario(nome, cpf, senha, tipo)
    if sucesso:
        flash("Conta criada com sucesso! Faça login abaixo.", "sucesso")
    else:
        flash("Este CPF já está cadastrado!", "erro")
    return redirect("/")

@app.route("/abrir_chamado", methods=["POST"])
def novo_chamado():
    usuario = session.get("usuario")
    if usuario and usuario[3] == "Cliente":
        titulo = request.form["titulo"]
        descricao = request.form["descricao"]
        prioridade = request.form["prioridade"]
        abrir_chamado(titulo, descricao, prioridade, usuario[0])
        flash("Chamado aberto com sucesso!", "sucesso")
    return redirect("/")

@app.route("/atualizar_status", methods=["POST"])
def m_status():
    usuario = session.get("usuario")
    if usuario and usuario[3] == "Técnico":
        id_chamado = request.form["id_chamado"]
        novo_status = request.form["novo_status"]
        atualizar_status(id_chamado, novo_status, usuario[0])
        flash(f"Status do chamado #{id_chamado} alterado para '{novo_status}'!", "sucesso")
    return redirect("/")

@app.route("/adicionar_comentario", methods=["POST"])
def novo_comentario():
    usuario = session.get("usuario")
    if usuario:
        texto = request.form["texto"]
        id_chamado = request.form["id_chamado"]
        adicionar_comentario(texto, id_chamado, usuario[0])
        flash("Comentário adicionado!", "sucesso")
    return redirect("/")

@app.route("/logout")
def logout():
    session.clear()
    flash("Você saiu da conta.", "sucesso")
    return redirect("/")

if __name__ == "__main__":
    app.run(debug=True)