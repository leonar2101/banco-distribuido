package projeto;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.net.Socket;
import java.util.Scanner;

public class BancoCliente {
    private static final ObjectMapper mapper = new ObjectMapper();
    private static String token = null;

    private static Socket socket = null;
    private static PrintWriter out = null;
    private static BufferedReader in = null;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String serverIP;
        int serverPort;

        System.out.println("Qual o IP do servidor? ");
        serverIP = scanner.nextLine();
        System.out.println("Qual a Porta do servidor? ");
        serverPort = scanner.nextInt();
        scanner.nextLine();

        if (conectar(serverIP, serverPort)) {
            while (true) {
                
                if (token == null) {
                    mostrarMenuPreLogin();
                } else {
                    mostrarMenuPosLogin();
                }

                String opcao = scanner.nextLine();

                try {
                    switch (opcao) {
                        case "0":
                            System.out.println("Saindo...");
                            desconectar();
                            return;
                        case "1":
                            // Opção 1: Criar Usuário - Sempre permitida
                            enviarRequisicao(criarUsuario(scanner));
                            break;
                        case "2":
                            // Opção 2: Fazer Login - Sempre permitida
                            enviarRequisicao(loginUsuario(scanner));
                            break;
                        case "3":
                            // Opções 3 a 7: Exigem token
                            if (token != null) enviarRequisicao(lerUsuario());
                            else System.out.println("Você precisa estar logado! (Opção 3)");
                            break;
                        case "4":
                            if (token != null) enviarRequisicao(atualizarUsuario(scanner));
                            else System.out.println("Você precisa estar logado! (Opção 4)");
                            break;
                        case "5":
                            if (token != null) enviarRequisicao(deletarUsuario());
                            else System.out.println("Você precisa estar logado! (Opção 5)");
                            break;
                        case "6":
                            if (token != null) enviarRequisicao(logoutUsuario());
                            else System.out.println("Você precisa estar logado! (Opção 6)");
                            break;
                        case "7":
                            if (token != null) enviarRequisicao(listarUsuariosConectados());
                            else System.out.println("Você precisa estar logado! (Opção 7)");
                            break;
                        default:
                            System.out.println("Opção inválida.");
                            break;
                    }
                } catch (Exception e) {
                    System.err.println("Erro: " + e.getMessage());
                }
            }
        } else {
            System.err.println("Falha ao conectar. Encerrando cliente.");
        }
    }
    
    private static boolean conectar(String ip, int porta) {
        try {
            socket = new Socket(ip, porta);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            MensagemRequisicao req = new MensagemRequisicao();
            req.operacao = "conectar";
            
            String jsonRequisicao = mapper.writeValueAsString(req);
            out.println(jsonRequisicao);
            
            String jsonResposta = in.readLine();
            
            Validator.validateServer(jsonResposta);
            MensagemResposta resposta = mapper.readValue(jsonResposta, MensagemResposta.class);
            
            if (resposta.status) {
                System.out.println("Conectado ao servidor com sucesso.");
                return true;
            } else {
                System.err.println("Erro ao conectar: " + resposta.info);
                desconectar();
                return false;
            }
            
        } catch (Exception e) {
            System.err.println("Não foi possível conectar ao servidor: " + e.getMessage());
            return false;
        }
    }

    private static void desconectar() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("Erro ao fechar a conexão.");
        }
        token = null;
    }

    private static void enviarRequisicao(MensagemRequisicao requisicao) {
        if (requisicao == null) return;
        if (socket == null || socket.isClosed()) {
            System.err.println("Erro: Conexão não está ativa. Reinicie para conectar.");
            return;
        }

        try {
            String jsonRequisicao = mapper.writeValueAsString(requisicao);
            System.out.println("Cliente enviou: " + jsonRequisicao);
            out.println(jsonRequisicao);

            String jsonResposta = in.readLine();
            System.out.println("Servidor respondeu: " + jsonResposta);

            Validator.validateServer(jsonResposta);

            MensagemResposta resposta = mapper.readValue(jsonResposta, MensagemResposta.class);
            processarResposta(resposta);
        } catch (Exception e) {
            System.err.println("Erro na comunicação com o servidor: " + e.getMessage());
            desconectar(); 
        }
    }

    private static void processarResposta(MensagemResposta resposta) {
        System.out.println("Status: " + (resposta.status ? "Sucesso" : "Falha"));
        System.out.println("Mensagem: " + resposta.info);

        if ("usuario_login".equals(resposta.operacao) && resposta.status) {
            token = resposta.token;
            System.out.println("Token recebido: " + token);
        } else if ("usuario_ler".equals(resposta.operacao) && resposta.status) {
            System.out.println("CPF: " + resposta.usuario.cpf);
            System.out.println("Nome: " + resposta.usuario.nome);
            System.out.println("Saldo: R$" + String.format("%.2f", resposta.usuario.saldo));
        } else if ("usuario_logout".equals(resposta.operacao) && resposta.status) {
            token = null; 
        } else if ("usuario_deletar".equals(resposta.operacao) && resposta.status) {
            token = null; 
        } else if ("usuarios_conectados".equals(resposta.operacao) && resposta.status) {
            System.out.println("\n--- Usuários Conectados ---");
            for (Usuario u : resposta.usuarios) {
                System.out.println("CPF: " + u.cpf + ", Nome: " + u.nome + ", Saldo: R$" + String.format("%.2f", u.saldo));
            }
        }
    }

    private static MensagemRequisicao criarUsuario(Scanner scanner) {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuario_criar";
        System.out.println("Digite o CPF (000.000.000-00): ");
        req.cpf = scanner.nextLine();
        System.out.println("Digite o nome: ");
        req.nome = scanner.nextLine();
        System.out.println("Digite a senha: ");
        req.senha = scanner.nextLine();
        return req;
    }

    private static MensagemRequisicao loginUsuario(Scanner scanner) {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuario_login";
        System.out.println("Digite o CPF: ");
        req.cpf = scanner.nextLine();
        System.out.println("Digite a senha: ");
        req.senha = scanner.nextLine();
        return req;
    }

    private static MensagemRequisicao lerUsuario() {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuario_ler";
        req.token = token;
        return req;
    }

    private static MensagemRequisicao atualizarUsuario(Scanner scanner) {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuario_atualizar";
        req.token = token;
        req.usuario = new Usuario();

        System.out.println("Qual campo deseja atualizar?");
        System.out.println("1. Nome");
        System.out.println("2. Senha");
        System.out.println("3. Ambos");
        System.out.print("Opção: ");
        String opcao = scanner.nextLine();

        switch (opcao) {
            case "1":
                System.out.println("Digite o novo nome: ");
                req.usuario.nome = scanner.nextLine();
                req.usuario.senha = null;
                break;
            case "2":
                System.out.println("Digite a nova senha: ");
                req.usuario.senha = scanner.nextLine();
                req.usuario.nome = null;
                break;
            case "3":
                System.out.println("Digite o novo nome: ");
                req.usuario.nome = scanner.nextLine();
                System.out.println("Digite a nova senha: ");
                req.usuario.senha = scanner.nextLine();
                break;
            default:
                System.out.println("Opção inválida. Nenhuma alteração será enviada.");
                return null;
        }
        return req;
    }

    private static MensagemRequisicao deletarUsuario() {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuario_deletar";
        req.token = token;
        return req;
    }

    private static MensagemRequisicao logoutUsuario() {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuario_logout";
        req.token = token;
        return req;
    }
    
    private static MensagemRequisicao listarUsuariosConectados() {
        MensagemRequisicao req = new MensagemRequisicao();
        req.operacao = "usuarios_conectados";
        req.token = token;
        return req;
    }

    private static void mostrarMenuPreLogin() {
        System.out.println("\n--- Menu ---");
        System.out.println("1. Criar Usuário");
        System.out.println("2. Fazer Login");
        System.out.println("0. Sair");
        System.out.print("Escolha uma opção: ");
    }
    
    private static void mostrarMenuPosLogin() {
        System.out.println("\n--- Menu ---");
        System.out.println("1. Criar Usuário");
        System.out.println("2. Fazer Login");
        System.out.println("3. Ver Dados do Usuário");
        System.out.println("4. Atualizar Dados do Usuário");
        System.out.println("5. Deletar Usuário");
        System.out.println("6. Logout");
        System.out.println("7. Listar Usuários Conectados");
        System.out.println("0. Sair");
        System.out.print("Escolha uma opção: ");
    }
}