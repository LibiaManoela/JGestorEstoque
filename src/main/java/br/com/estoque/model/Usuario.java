package br.com.estoque.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Usuario {

    @JsonProperty("id")
    private Long id;
    @JsonProperty("nome")
    private String nome;
    @JsonProperty("cargo")
    private String cargo;
    @JsonProperty("matricula")
    private String matricula;
    @JsonProperty("equipe")
    private String equipe;
    @JsonProperty("turno")
    private String turno;
    @JsonProperty("nivel_permissao")
    private String nivelPermissao;
    @JsonProperty("pode_excluir_itens")
    private Boolean podeExcluirItens;
    @JsonProperty("pode_aprovar_reposicao")
    private Boolean podeAprovarReposicao;
    @JsonProperty("ativo")
    private Boolean ativo;
    @JsonProperty("avatar_cor")
    private String avatarCor;
    @JsonProperty("idioma_preferido")
    private String idiomaPreferido;
    @JsonProperty("tema_preferido")
    private String temaPreferido;
    @JsonProperty("total_registros_criados")
    private Integer totalRegistrosCriados;
    @JsonProperty("total_movimentacoes")
    private Integer totalMovimentacoes;
    @JsonProperty("observacoes")
    private String observacoes;
    @JsonProperty("ultimo_acesso_em")
    private String ultimoAcessoEm;
    @JsonProperty("criado_em")
    private String criadoEm;
    @JsonProperty("atualizado_em")
    private String atualizadoEm;

    public Usuario() {
    }

    public Usuario(Long id, String nome, String cargo) {
        this.id = id;
        this.nome = nome;
        this.cargo = cargo;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }

    public String getEquipe() { return equipe; }
    public void setEquipe(String equipe) { this.equipe = equipe; }

    public String getTurno() { return turno; }
    public void setTurno(String turno) { this.turno = turno; }

    public String getNivelPermissao() { return nivelPermissao; }
    public void setNivelPermissao(String nivelPermissao) { this.nivelPermissao = nivelPermissao; }

    public Boolean getPodeExcluirItens() { return podeExcluirItens; }
    public void setPodeExcluirItens(Boolean podeExcluirItens) { this.podeExcluirItens = podeExcluirItens; }

    public Boolean getPodeAprovarReposicao() { return podeAprovarReposicao; }
    public void setPodeAprovarReposicao(Boolean podeAprovarReposicao) {
        this.podeAprovarReposicao = podeAprovarReposicao;
    }

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }

    public String getAvatarCor() { return avatarCor; }
    public void setAvatarCor(String avatarCor) { this.avatarCor = avatarCor; }

    public String getIdiomaPreferido() { return idiomaPreferido; }
    public void setIdiomaPreferido(String idiomaPreferido) { this.idiomaPreferido = idiomaPreferido; }

    public String getTemaPreferido() { return temaPreferido; }
    public void setTemaPreferido(String temaPreferido) { this.temaPreferido = temaPreferido; }

    public Integer getTotalRegistrosCriados() { return totalRegistrosCriados; }
    public void setTotalRegistrosCriados(Integer totalRegistrosCriados) {
        this.totalRegistrosCriados = totalRegistrosCriados;
    }

    public Integer getTotalMovimentacoes() { return totalMovimentacoes; }
    public void setTotalMovimentacoes(Integer totalMovimentacoes) { this.totalMovimentacoes = totalMovimentacoes; }

    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public String getUltimoAcessoEm() { return ultimoAcessoEm; }
    public void setUltimoAcessoEm(String ultimoAcessoEm) { this.ultimoAcessoEm = ultimoAcessoEm; }

    public String getCriadoEm() { return criadoEm; }
    public void setCriadoEm(String criadoEm) { this.criadoEm = criadoEm; }

    public String getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(String atualizadoEm) { this.atualizadoEm = atualizadoEm; }

    @Override
    public String toString() {
        if (nome == null || nome.isBlank()) {
            return "";
        }
        if (cargo != null && !cargo.isBlank()) {
            return nome + " (" + cargo + ")";
        }
        return nome;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Usuario other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
