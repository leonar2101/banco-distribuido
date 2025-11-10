package projeto;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;

public class GerenciadorDeCliente extends Thread {
    private final Socket clientSocket;
    private final ServicoBancario servico;
    private final ObjectMapper mapper = new ObjectMapper();

    public GerenciadorDeCliente(Socket socket, ServicoBancario servico) {
        this.clientSocket = socket;
        this.servico = servico;
    }

    @Override
    public void run() {
        try (PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()))) {

            String jsonRequisicao;
            String jsonResposta = "";

            // Lida com a primeira requisição (conectar) separadamente
            if ((jsonRequisicao = in.readLine()) != null) {
                System.out.println("Servidor recebeu: " + jsonRequisicao);
                
                MensagemResposta resposta = new MensagemResposta();
                try {
                    Validator.validateClient(jsonRequisicao);
                    MensagemRequisicao requisicao = mapper.readValue(jsonRequisicao, MensagemRequisicao.class);
                    
                    if ("conectar".equals(requisicao.operacao)) {
                        resposta.operacao = "conectar";
                        resposta.status = true;
                        resposta.info = "Servidor conectado com sucesso.";
                    } else {
                        resposta.operacao = "erro";
                        resposta.status = false;
                        resposta.info = "Primeira requisição deve ser 'conectar'.";
                    }
                } catch (Exception e) {
                    resposta.operacao = "erro";
                    resposta.status = false;
                    resposta.info = "Erro: " + e.getMessage();
                }

                jsonResposta = mapper.writeValueAsString(resposta);
                out.println(jsonResposta);
                System.out.println("Servidor enviou: " + jsonResposta);

                if (resposta.status) {
                    while ((jsonRequisicao = in.readLine()) != null) {
                        System.out.println("Servidor recebeu: " + jsonRequisicao);
        
                        resposta = new MensagemResposta();
                        try {
                            Validator.validateClient(jsonRequisicao);
        
                            MensagemRequisicao requisicao = mapper.readValue(jsonRequisicao, MensagemRequisicao.class);
                            resposta.operacao = requisicao.operacao;
        
                            switch (requisicao.operacao) {
                                case "usuario_criar":
                                    boolean criado = servico.criarUsuario(requisicao.nome, requisicao.cpf, requisicao.senha);
                                    resposta.status = criado;
                                    resposta.info = criado ? "Usuário criado com sucesso." : "Erro ao criar usuário.";
                                    break;
                                case "usuario_login":
                                    String token = servico.loginUsuario(requisicao.cpf, requisicao.senha);
                                    if (token != null) {
                                        resposta.status = true;
                                        resposta.info = "Login bem-sucedido.";
                                        resposta.token = token;
                                    } else {
                                        resposta.status = false;
                                        resposta.info = "Credenciais inválidas.";
                                    }
                                    break;
                                case "usuario_ler":
                                    Usuario usuario = servico.lerUsuario(requisicao.token);
                                    if (usuario != null) {
                                        resposta.status = true;
                                        resposta.info = "Dados do usuário recuperados com sucesso.";
                                        resposta.usuario = usuario;
                                    } else {
                                        resposta.status = false;
                                        resposta.info = "Token inválido.";
                                    }
                                    break;
                                case "usuario_atualizar":
                                    boolean atualizado = servico.atualizarUsuario(requisicao.token, requisicao.usuario.nome, requisicao.usuario.senha);
                                    resposta.status = atualizado;
                                    resposta.info = atualizado ? "Dados do usuário atualizados com sucesso." : "Erro ao atualizar dados ou token inválido.";
                                    break;
                                case "usuario_deletar":
                                    boolean deletado = servico.deletarUsuario(requisicao.token);
                                    resposta.status = deletado;
                                    resposta.info = deletado ? "Usuário deletado com sucesso." : "Token inválido.";
                                    break;
                                case "usuario_logout":
                                    boolean logout = servico.logoutUsuario(requisicao.token);
                                    resposta.status = logout;
                                    resposta.info = logout ? "Logout realizado com sucesso." : "Token inválido.";
                                    break;
                                case "usuarios_conectados":
                                    List<Usuario> usuarios = servico.listarUsuariosConectados();
                                    resposta.status = true;
                                    resposta.info = "Lista de usuários conectados recuperada com sucesso.";
                                    resposta.usuarios = usuarios;
                                    break;
                                default:
                                    resposta.status = false;
                                    resposta.info = "Operação desconhecida.";
                                    resposta.operacao = "erro";
                                    break;
                            }
                        } catch (Exception e) {
                            resposta.status = false;
                            resposta.info = "Erro: " + e.getMessage();
                            resposta.operacao = "erro";
                            System.err.println("Erro no processamento da requisição: " + e.getMessage());
                        }
        
                        jsonResposta = mapper.writeValueAsString(resposta);
                        out.println(jsonResposta);
                        System.out.println("Servidor enviou: " + jsonResposta);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Problema na comunicação com o cliente: " + e.getMessage());
        } finally {
            try {
                if (clientSocket != null) {
                    clientSocket.close();
                }
            } catch (IOException e) {
                System.err.println("Erro ao fechar o socket do cliente.");
            }
        }
    }
}