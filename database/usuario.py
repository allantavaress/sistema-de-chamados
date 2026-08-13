import sqlite3
from werkzeug.security import generate_password_hash, check_password_hash

def cadastrar_usuario(nome, cpf, senha, tipo):
    try:
        conexao = sqlite3.connect("chamados.db")
        cursor = conexao.cursor()

        senha_hash = generate_password_hash(senha)

        cursor.execute("""
            INSERT INTO usuarios (nome, cpf, senha, tipo)
            VALUES (?, ?, ?, ?)
        """, (nome, cpf, senha_hash, tipo))

        conexao.commit()
        conexao.close()
        print(f"✅ Usuário '{nome}' cadastrado com sucesso!")
        return True
    except sqlite3.IntegrityError:
        print("❌ Erro: Já existe um usuário cadastrado com esse CPF!")
        return False


def fazer_login(cpf, senha):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    # Busca o usuário pelo CPF
    cursor.execute("""
        SELECT id, nome, cpf, tipo, senha FROM usuarios
        WHERE cpf = ?
    """, (cpf,))

    usuario = cursor.fetchone()
    conexao.close()

    if usuario:
        senha_salva_hash = usuario[4]
        if check_password_hash(senha_salva_hash, senha):
            print(f"\n✅ Bem-vindo(a), {usuario[1]}! (Perfil: {usuario[3]})")
            return (usuario[0], usuario[1], usuario[2], usuario[3])
    
    print("\n❌ CPF ou senha incorretos!")
    return None