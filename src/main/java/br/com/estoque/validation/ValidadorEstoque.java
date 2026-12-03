package br.com.estoque.validation;

import br.com.estoque.model.Usuario;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

// Regras de validação dos campos do formulário (obrigatórios, formato de SKU e intervalos numéricos).
public class ValidadorEstoque {
    private static final Pattern PADRAO_SKU = Pattern.compile("^[A-Z0-9-]{4,15}$");
    private static final Pattern PADRAO_CARACTERES_SKU = Pattern.compile("^[A-Z0-9-]+$");

    public static Map<String, String> validarFormulario(
            String nome,
            String sku,
            String categoria,
            String quantidadeTexto,
            String estoqueMinimoTexto,
            String precoTexto
    ) {
        return new ValidadorEstoque().validarCamposBrutos(
                nome, sku, categoria, quantidadeTexto, estoqueMinimoTexto, precoTexto
        );
    }

    public Map<String, String> validarCamposBrutos(
            String nome,
            String sku,
            String categoria,
            String quantidadeTexto,
            String estoqueMinimoTexto,
            String precoTexto
    ) {
        Map<String, String> erros = new LinkedHashMap<>();

        registrarSeErro(erros, "nome", validarNome(nome));
        registrarSeErro(erros, "sku", validarSku(sku));
        registrarSeErro(erros, "categoria", validarCategoria(categoria));
        registrarSeErro(erros, "quantidade", validarQuantidade(quantidadeTexto));
        registrarSeErro(erros, "estoqueMinimo", validarEstoqueMinimo(estoqueMinimoTexto));
        registrarSeErro(erros, "preco", validarPreco(precoTexto));

        return erros;
    }

    public static String validarNome(String nome) {
        String valor = nome == null ? "" : nome.trim();
        if (valor.isEmpty()) {
            return "Informe o nome do material.";
        }
        if (valor.length() < 3) {
            return "Digite pelo menos 3 caracteres (atual: " + valor.length() + ").";
        }
        if (valor.length() > 80) {
            return "Use no máximo 80 caracteres (atual: " + valor.length() + ").";
        }
        return null;
    }

    public static String validarSku(String sku) {
        String valor = sku == null ? "" : sku.trim().toUpperCase(Locale.ROOT);
        if (valor.isEmpty()) {
            return "Informe o código SKU (ex.: MAT-001).";
        }
        if (!PADRAO_CARACTERES_SKU.matcher(valor).matches()) {
            return "Use apenas letras, números e hífen, sem espaços (ex.: MAT-001).";
        }
        if (!PADRAO_SKU.matcher(valor).matches()) {
            return "O SKU deve ter entre 4 e 15 caracteres (atual: " + valor.length() + ").";
        }
        return null;
    }

    public static String validarCategoria(String categoria) {
        if (categoria == null || categoria.trim().isEmpty()) {
            return "Selecione uma categoria na lista.";
        }
        return null;
    }

    public static String validarResponsavel(Usuario responsavel) {
        if (responsavel == null || responsavel.getId() == null) {
            return "Selecione um usuário responsável.";
        }
        return null;
    }

    public static String validarNomeUsuario(String nome) {
        String valor = nome == null ? "" : nome.trim();
        if (valor.isEmpty()) {
            return "Informe o nome do usuário.";
        }
        if (valor.length() < 2) {
            return "Digite pelo menos 2 caracteres (atual: " + valor.length() + ").";
        }
        if (valor.length() > 80) {
            return "Use no máximo 80 caracteres (atual: " + valor.length() + ").";
        }
        return null;
    }

    public static String validarQuantidade(String quantidadeTexto) {
        String valor = quantidadeTexto == null ? "" : quantidadeTexto.trim();
        if (valor.isEmpty()) {
            return "Informe a quantidade atual.";
        }
        try {
            int quantidade = Integer.parseInt(valor);
            if (quantidade < 0) {
                return "A quantidade não pode ser negativa.";
            }
            if (quantidade > 100000) {
                return "A quantidade máxima permitida é 100.000.";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Digite apenas números inteiros (ex.: 25).";
        }
    }

    public static String validarEstoqueMinimo(String estoqueMinimoTexto) {
        String valor = estoqueMinimoTexto == null ? "" : estoqueMinimoTexto.trim();
        if (valor.isEmpty()) {
            return "Informe o estoque mínimo.";
        }
        try {
            int minimo = Integer.parseInt(valor);
            if (minimo < 1) {
                return "O estoque mínimo deve ser de pelo menos 1 unidade.";
            }
            if (minimo > 1000) {
                return "O estoque mínimo máximo permitido é 1.000.";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Digite apenas números inteiros (ex.: 10).";
        }
    }

    public static String validarPreco(String precoTexto) {
        String valor = precoTexto == null ? "" : precoTexto.trim();
        if (valor.isEmpty()) {
            return "Informe o preço unitário.";
        }
        try {
            double preco = interpretarPreco(valor);
            if (!Double.isFinite(preco) || preco <= 0.0) {
                return "O preço unitário deve ser maior que R$ 0,00.";
            }
            if (preco > 1000000.0) {
                return "O preço máximo permitido é R$ 1.000.000,00.";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Digite um valor numérico válido (ex.: 19,90).";
        }
    }

    /**
     * Interpreta preços digitados com prefixo "R$", espaços ou separadores pt-BR/en-US.
     */
    public static double interpretarPreco(String precoTexto) {
        if (precoTexto == null) {
            throw new NumberFormatException("Preço nulo");
        }
        String limpo = precoTexto.trim()
                .replace("R$", "")
                .replace("r$", "")
                .replaceAll("\\s+", "");

        if (limpo.isEmpty()) {
            throw new NumberFormatException("Preço vazio");
        }

        int ultimaVirgula = limpo.lastIndexOf(',');
        int ultimoPonto = limpo.lastIndexOf('.');

        if (ultimaVirgula >= 0 && ultimoPonto >= 0) {
            if (ultimaVirgula > ultimoPonto) {
                limpo = limpo.replace(".", "").replace(",", ".");
            } else {
                limpo = limpo.replace(",", "");
            }
        } else if (ultimaVirgula >= 0) {
            limpo = limpo.replace(",", ".");
        }

        if (!limpo.matches("[+-]?(\\d+(\\.\\d+)?|\\.\\d+)")) {
            throw new NumberFormatException("Formato de preço inválido");
        }

        return Double.parseDouble(limpo);
    }

    private static void registrarSeErro(Map<String, String> erros, String campo, String mensagem) {
        if (mensagem != null) {
            erros.put(campo, mensagem);
        }
    }
}
