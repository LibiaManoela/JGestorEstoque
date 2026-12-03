package br.com.estoque.service;

import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public final class MensagemErroApi {

    private MensagemErroApi() {
    }

    public static String paraUsuario(Throwable erro) {
        Throwable causa = causaRaiz(erro);
        if (causa instanceof ApiException apiErro) {
            return mensagemHttp(apiErro.getStatusCode());
        }
        if (causa instanceof HttpTimeoutException) {
            return "A comunicação com o servidor excedeu o tempo limite. Verifique a conexão e tente novamente.";
        }
        if (causa instanceof UnknownHostException || causa instanceof ConnectException
                || causa instanceof IOException) {
            return "Não foi possível conectar ao servidor. Verifique sua conexão com a internet e tente novamente.";
        }
        if (causa instanceof IllegalStateException
                && causa.getMessage() != null
                && causa.getMessage().contains("SUPABASE_PUBLISHABLE_KEY")) {
            return "A configuração da API está incompleta. Defina a chave no ambiente ou no arquivo config.properties e reinicie o aplicativo.";
        }
        return "Ocorreu um erro inesperado. Tente novamente; se o problema continuar, consulte o registro técnico.";
    }

    private static String mensagemHttp(int statusCode) {
        return switch (statusCode) {
            case 400, 422 -> "Os dados enviados foram rejeitados. Revise os campos e a configuração da tabela.";
            case 401 -> "A API não reconheceu a chave configurada. Confira as credenciais do Supabase.";
            case 403 -> "A API recusou o acesso. Verifique as permissões e as políticas RLS da tabela.";
            case 404 -> "O recurso solicitado não foi encontrado. Confira o nome da tabela e as migrations aplicadas.";
            case 409 -> "Há um conflito com dados já cadastrados. Verifique valores únicos, como SKU, matrícula ou login.";
            case 429 -> "Muitas solicitações foram feitas em sequência. Aguarde um momento e tente novamente.";
            default -> statusCode >= 500
                    ? "O serviço do Supabase está indisponível ou apresentou uma falha. Tente novamente em instantes."
                    : "A API recusou a solicitação (HTTP " + statusCode + "). Consulte o registro técnico se persistir.";
        };
    }

    private static Throwable causaRaiz(Throwable erro) {
        Throwable atual = erro;
        while ((atual instanceof CompletionException || atual instanceof ExecutionException)
                && atual.getCause() != null) {
            atual = atual.getCause();
        }
        return atual;
    }
}
