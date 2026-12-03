package br.com.estoque.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MovimentacaoEstoque {

    @JsonProperty("id")
    private Long id;
    @JsonProperty("item_id")
    private Long itemId;
    @JsonProperty("item_nome")
    private String itemNome;
    @JsonProperty("item_sku")
    private String itemSku;
    @JsonProperty("usuario_id")
    private Long usuarioId;
    @JsonProperty("operador_id")
    private Long operadorId;
    @JsonProperty("tipo_movimentacao")
    private String tipoMovimentacao;
    @JsonProperty("quantidade_delta")
    private Integer quantidadeDelta;
    @JsonProperty("quantidade_anterior")
    private Integer quantidadeAnterior;
    @JsonProperty("quantidade_nova")
    private Integer quantidadeNova;
    @JsonProperty("origem")
    private String origem;
    @JsonProperty("motivo")
    private String motivo;
    @JsonProperty("criado_em")
    private String criadoEm;
    @JsonProperty("item")
    private ItemEstoque item;
    @JsonProperty("usuario")
    private Usuario usuario;
    @JsonProperty("operador")
    private Usuario operador;

    public Long getId() { return id; }
    public Long getItemId() { return itemId; }
    public String getItemNome() { return itemNome; }
    public String getItemSku() { return itemSku; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getOperadorId() { return operadorId; }
    public String getTipoMovimentacao() { return tipoMovimentacao; }
    public Integer getQuantidadeDelta() { return quantidadeDelta; }
    public Integer getQuantidadeAnterior() { return quantidadeAnterior; }
    public Integer getQuantidadeNova() { return quantidadeNova; }
    public String getOrigem() { return origem; }
    public String getMotivo() { return motivo; }
    public String getCriadoEm() { return criadoEm; }
    public ItemEstoque getItem() { return item; }
    public Usuario getUsuario() { return usuario; }
    public Usuario getOperador() { return operador; }
}
