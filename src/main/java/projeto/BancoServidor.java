package projeto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;

public class BancoServidor {
    public static void main(String[] args) throws IOException {
        int porta = 0;
        ServicoBancario servico = new ServicoBancario();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.println("Qual porta o servidor deve usar? ");
            porta = Integer.parseInt(br.readLine());
        } catch (NumberFormatException e) {
            System.err.println("Porta inválida. Usando 12345.");
            porta = 12345;
        }

        System.out.println("Servidor carregado na porta " + porta);
        System.out.println("Aguardando conexão....\n");

        try (ServerSocket serverSocket = new ServerSocket(porta)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Novo cliente conectado: " + clientSocket.getInetAddress().getHostAddress());
                new GerenciadorDeCliente(clientSocket, servico).start();
            }
        } catch (IOException e) {
            System.err.println("Erro ao iniciar o servidor na porta " + porta + ": " + e.getMessage());
        }
    }
}