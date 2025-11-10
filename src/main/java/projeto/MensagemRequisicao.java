package projeto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL) 
public class MensagemRequisicao {
    public String operacao;
    public String cpf;
    public String senha;
    public String nome;
    public String token;
    public Usuario usuario;
}