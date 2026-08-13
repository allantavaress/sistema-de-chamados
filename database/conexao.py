import sqlite3

def criar_banco():
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    # Tabela de Usuários (com CPF no lugar do email)
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS usuarios (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            nome TEXT NOT NULL,
            cpf TEXT UNIQUE NOT NULL,
            senha TEXT NOT NULL,
            tipo TEXT NOT NULL
        )
    """)

    # Tabela de Chamados
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS chamados (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            titulo TEXT NOT NULL,
            descricao TEXT NOT NULL,
            status TEXT NOT NULL,
            prioridade TEXT NOT NULL,
            id_cliente INTEGER NOT NULL,
            id_tecnico INTEGER,
            FOREIGN KEY (id_cliente) REFERENCES usuarios (id),
            FOREIGN KEY (id_tecnico) REFERENCES usuarios (id)
        )
    """)

    # Tabela de Comentários
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS comentarios (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            texto TEXT NOT NULL,
            data_hora DATETIME DEFAULT CURRENT_TIMESTAMP,
            id_chamado INTEGER NOT NULL,
            id_usuario INTEGER NOT NULL,
            FOREIGN KEY (id_chamado) REFERENCES chamados (id),
            FOREIGN KEY (id_usuario) REFERENCES usuarios (id)
        )
    """)

    conexao.commit()
    conexao.close()