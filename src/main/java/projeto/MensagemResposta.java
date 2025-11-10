package projeto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class MensagemResposta {
    public String operacao;
    public boolean status;
    public String info;
    public String token;
    public Usuario usuario;
    public List<Usuario> usuarios;
}