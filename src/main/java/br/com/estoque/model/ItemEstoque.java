package br.com.estoque.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

// Modelo de dados do material (id, nome, sku, categoria, quantidade, estoqueMinimo, precoUnitario).
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ItemEstoque {

    @JsonProperty("id")
    private Integer id;

    @JsonProperty("nome")
    private String nome;

    @JsonProperty("sku")
    private String sku;

    @JsonProperty("categoria")
    private String categoria;

    @JsonProperty("quantidade")
    private Integer quantidade;

    @JsonProperty("estoque_minimo")
    private Integer estoqueMinimo;

    @JsonProperty("preco_unitario")
    private Double precoUnitario;

    @JsonProperty("usuario_id")
    private Integer usuarioId;

    @JsonProperty("usuarios")
    private Usuario usuario;

    public ItemEstoque() {
    }

    public ItemEstoque(Integer id, String nome, String sku, String categoria,
                       Integer quantidade, Integer estoqueMinimo, Double precoUnitario) {
        this(id, nome, sku, categoria, quantidade, estoqueMinimo, precoUnitario, null, null);
    }

    public ItemEstoque(Integer id, String nome, String sku, String categoria,
                       Integer quantidade, Integer estoqueMinimo, Double precoUnitario,
                       Integer usuarioId, Usuario usuario) {
        this.id = id;
        this.nome = nome;
        this.sku = sku;
        this.categoria = categoria;
        this.quantidade = quantidade;
        this.estoqueMinimo = estoqueMinimo;
        this.precoUnitario = precoUnitario;
        this.usuarioId = usuarioId;
        this.usuario = usuario;
    }

    @JsonIgnore
    public boolean isEstoqueCritico() {
        return quantidade != null && estoqueMinimo != null && quantidade <= estoqueMinimo;
    }

    @JsonIgnore
    public String getNomeResponsavel() {
        if (usuario != null && usuario.getNome() != null && !usuario.getNome().isBlank()) {
            return usuario.getNome();
        }
        return "Não atribuído";
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { this.quantidade = quantidade; }

    public Integer getEstoqueMinimo() { return estoqueMinimo; }
    public void setEstoqueMinimo(Integer estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }

    public Double getPrecoUnitario() { return precoUnitario; }
    public void setPrecoUnitario(Double precoUnitario) { this.precoUnitario = precoUnitario; }

    public Integer getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Integer usuarioId) { this.usuarioId = usuarioId; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

}
