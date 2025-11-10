package projeto;

import java.util.Objects;

public enum RulesEnum {
    CONECTAR("conectar"),
    USUARIO_LOGIN("usuario_login"),
    USUARIO_LOGOUT("usuario_logout"),
    USUARIO_CRIAR("usuario_criar"),
    USUARIO_LER("usuario_ler"),
    USUARIO_ATUALIZAR("usuario_atualizar"),
    USUARIO_DELETAR("usuario_deletar"),
    TRANSACAO_CRIAR("transacao_criar"),
    TRANSACAO_LER("transacao_ler"),
    DEPOSITAR("depositar"),
    USUARIOS_CONECTADOS("usuarios_conectados");

    RulesEnum(String rule) {
        this.rule = rule;
    }

    private final String rule;

    public String getValue() {
        return rule;
    }

    public static RulesEnum getEnum(String rule) throws Exception {
        Objects.requireNonNull(rule, "O valor da regra não pode ser nulo.");
        for (RulesEnum enumConstant : RulesEnum.values()) {
            if (enumConstant.getValue().equalsIgnoreCase(rule)) {
                return enumConstant;
            }
        }
        throw new IllegalArgumentException("Nenhuma regra encontrada para o valor: " + rule);
    }
}