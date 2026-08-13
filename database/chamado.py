import sqlite3

def abrir_chamado(titulo, descricao, prioridade, id_cliente):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    cursor.execute("""
        INSERT INTO chamados (titulo, descricao, status, prioridade, id_cliente)
        VALUES (?, ?, 'Aberto', ?, ?)
    """, (titulo, descricao, prioridade, id_cliente))

    conexao.commit()
    conexao.close()
    print(f"✅ Chamado '{titulo}' aberto com sucesso!")

def listar_chamados(id_usuario=None, tipo_usuario=None):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    if tipo_usuario == "Cliente":
        cursor.execute("SELECT id, titulo, status, prioridade FROM chamados WHERE id_cliente = ?", (id_usuario,))
    else:
        cursor.execute("SELECT id, titulo, status, prioridade FROM chamados")

    chamados = cursor.fetchall()
    conexao.close()
    return chamados

def atualizar_status(id_chamado, novo_status, id_tecnico):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    cursor.execute("""
        UPDATE chamados
        SET status = ?, id_tecnico = ?
        WHERE id = ?
    """, (novo_status, id_tecnico, id_chamado))

    conexao.commit()
    
    # rowcount nos diz quantas linhas sofreram alteração no banco
    linhas_afetadas = cursor.rowcount
    conexao.close()

    if linhas_afetadas > 0:
        print(f"🔄 Status do chamado #{id_chamado} alterado para '{novo_status}'!")
        return True
    else:
        print(f"❌ Erro: O chamado #{id_chamado} não existe no sistema!")
        return False

def adicionar_comentario(texto, id_chamado, id_usuario):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    cursor.execute("""
        INSERT INTO comentarios (texto, id_chamado, id_usuario)
        VALUES (?, ?, ?)
    """, (texto, id_chamado, id_usuario))

    conexao.commit()
    conexao.close()
    print("💬 Comentário adicionado com sucesso!")

def listar_comentarios(id_chamado):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    # Faz um JOIN com a tabela de usuários para pegar o nome de quem comentou!
    cursor.execute("""
        SELECT c.texto, c.data_hora, u.nome, u.tipo
        FROM comentarios c
        JOIN usuarios u ON c.id_usuario = u.id
        WHERE c.id_chamado = ?
        ORDER BY c.id ASC
    """, (id_chamado,))

    comentarios = cursor.fetchall()
    conexao.close()
    return comentarios

def listar_chamados(id_usuario=None, tipo_usuario=None, status_filtro=None):
    conexao = sqlite3.connect("chamados.db")
    cursor = conexao.cursor()

    # Base da consulta SQL
    query = "SELECT id, titulo, status, prioridade FROM chamados WHERE 1=1"
    parametros = []

    # Se for Cliente, filtra apenas os chamados dele
    if tipo_usuario == "Cliente":
        query += " AND id_cliente = ?"
        parametros.append(id_usuario)

    # Se um filtro de status foi selecionado
    if status_filtro and status_filtro != "Todos":
        query += " AND status = ?"
        parametros.append(status_filtro)

    cursor.execute(query, parametros)
    chamados = cursor.fetchall()
    conexao.close()
    return chamados