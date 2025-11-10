package projeto;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ServicoBancario {

    private static final String DB_URL = "jdbc:sqlite:banco_bancario.db";

    public ServicoBancario() {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            System.out.println("Conexão com o banco de dados SQLite estabelecida.");
            createTables(conn);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTables(Connection conn) throws SQLException {
        String sqlUsuarios = "CREATE TABLE IF NOT EXISTS usuarios (" +
                "cpf TEXT PRIMARY KEY, " +
                "nome TEXT, " +
                "senha TEXT, " +
                "saldo REAL DEFAULT 0.0)";
        String sqlSessoes = "CREATE TABLE IF NOT EXISTS sessoes (" +
                "token TEXT PRIMARY KEY, " +
                "cpf TEXT UNIQUE)";

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sqlUsuarios);
            stmt.execute(sqlSessoes);
            System.out.println("Tabelas de usuários e sessões criadas.");
        }
    }

    public boolean criarUsuario(String nome, String cpf, String senha) {
        String sql = "INSERT INTO usuarios(nome, cpf, senha) VALUES(?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, nome);
            pstmt.setString(2, cpf);
            pstmt.setString(3, senha);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Erro ao criar usuário: " + e.getMessage());
            return false;
        }
    }

    public String loginUsuario(String cpf, String senha) {
        String sql = "SELECT * FROM usuarios WHERE cpf = ? AND senha = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cpf);
            pstmt.setString(2, senha);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String token = UUID.randomUUID().toString();
                String sqlSessao = "INSERT OR REPLACE INTO sessoes(token, cpf) VALUES(?, ?)";
                try (PreparedStatement pstmtSessao = conn.prepareStatement(sqlSessao)) {
                    pstmtSessao.setString(1, token);
                    pstmtSessao.setString(2, cpf);
                    pstmtSessao.executeUpdate();
                }
                return token;
            }
        } catch (SQLException e) {
            System.err.println("Erro de login: " + e.getMessage());
        }
        return null;
    }

    public Usuario lerUsuario(String token) {
        String sqlSessao = "SELECT cpf FROM sessoes WHERE token = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmtSessao = conn.prepareStatement(sqlSessao)) {
            pstmtSessao.setString(1, token);
            ResultSet rsSessao = pstmtSessao.executeQuery();
            if (rsSessao.next()) {
                String cpf = rsSessao.getString("cpf");
                String sqlUsuario = "SELECT * FROM usuarios WHERE cpf = ?";
                try (PreparedStatement pstmtUsuario = conn.prepareStatement(sqlUsuario)) {
                    pstmtUsuario.setString(1, cpf);
                    ResultSet rsUsuario = pstmtUsuario.executeQuery();
                    if (rsUsuario.next()) {
                        Usuario usuario = new Usuario();
                        usuario.cpf = rsUsuario.getString("cpf");
                        usuario.nome = rsUsuario.getString("nome");
                        usuario.saldo = rsUsuario.getDouble("saldo");
                        // O CORRETO É NÃO RETORNAR A SENHA PARA O CLIENTE
                        usuario.senha = null; // AQUI ESTÁ A CORREÇÃO
                        return usuario;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao ler dados do usuário: " + e.getMessage());
        }
        return null;
    }
    
    public boolean logoutUsuario(String token) {
        String sql = "DELETE FROM sessoes WHERE token = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, token);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao realizar logout: " + e.getMessage());
            return false;
        }
    }

    public boolean deletarUsuario(String token) {
        String sqlSessao = "SELECT cpf FROM sessoes WHERE token = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmtSessao = conn.prepareStatement(sqlSessao)) {
            pstmtSessao.setString(1, token);
            ResultSet rsSessao = pstmtSessao.executeQuery();
            if (rsSessao.next()) {
                String cpf = rsSessao.getString("cpf");
                String sqlDeletarUsuario = "DELETE FROM usuarios WHERE cpf = ?";
                String sqlDeletarSessao = "DELETE FROM sessoes WHERE cpf = ?";
                try (PreparedStatement pstmtUsuario = conn.prepareStatement(sqlDeletarUsuario);
                     PreparedStatement pstmtSessao2 = conn.prepareStatement(sqlDeletarSessao)) {
                    pstmtUsuario.setString(1, cpf);
                    pstmtUsuario.executeUpdate();
                    pstmtSessao2.setString(1, cpf);
                    pstmtSessao2.executeUpdate();
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao deletar usuário: " + e.getMessage());
        }
        return false;
    }
    
    public boolean atualizarUsuario(String token, String novoNome, String novaSenha) {
        String sqlCpf = "SELECT cpf FROM sessoes WHERE token = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmtCpf = conn.prepareStatement(sqlCpf)) {
            pstmtCpf.setString(1, token);
            ResultSet rsCpf = pstmtCpf.executeQuery();
            if (rsCpf.next()) {
                String cpf = rsCpf.getString("cpf");
                StringBuilder sqlUpdate = new StringBuilder("UPDATE usuarios SET ");
                boolean primeiroCampo = true;

                if (novoNome != null && !novoNome.isEmpty()) {
                    sqlUpdate.append("nome = ?");
                    primeiroCampo = false;
                }
                if (novaSenha != null && !novaSenha.isEmpty()) {
                    if (!primeiroCampo) {
                        sqlUpdate.append(", ");
                    }
                    sqlUpdate.append("senha = ?");
                }
                sqlUpdate.append(" WHERE cpf = ?");

                try (PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdate.toString())) {
                    int paramIndex = 1;
                    if (novoNome != null && !novoNome.isEmpty()) {
                        pstmtUpdate.setString(paramIndex++, novoNome);
                    }
                    if (novaSenha != null && !novaSenha.isEmpty()) {
                        pstmtUpdate.setString(paramIndex++, novaSenha);
                    }
                    pstmtUpdate.setString(paramIndex, cpf);
                    pstmtUpdate.executeUpdate();
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao atualizar usuário: " + e.getMessage());
        }
        return false;
    }
    
    public List<Usuario> listarUsuariosConectados() {
        List<Usuario> usuariosConectados = new ArrayList<>();
        String sql = "SELECT u.cpf, u.nome, u.saldo FROM sessoes s JOIN usuarios u ON s.cpf = u.cpf";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Usuario usuario = new Usuario();
                usuario.cpf = rs.getString("cpf");
                usuario.nome = rs.getString("nome");
                usuario.saldo = rs.getDouble("saldo");
                usuariosConectados.add(usuario);
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar usuários conectados: " + e.getMessage());
        }
        return usuariosConectados;
    }
}