package br.com.estoque.service;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.Properties;

public final class ConfiguracaoAplicacao {
    private static final String ARQUIVO_CONFIGURACAO = "config.properties";
    private static final Properties PROPRIEDADES = carregarPropriedades();

    private ConfiguracaoAplicacao() {
    }

    public static String obter(String nome) {
        return resolver(nome, System.getenv(nome), PROPRIEDADES);
    }

    static String resolver(String nome, String valorAmbiente, Properties propriedades) {
        if (valorAmbiente != null && !valorAmbiente.isBlank()) {
            return valorAmbiente.trim();
        }
        String valorArquivo = propriedades.getProperty(nome);
        return valorArquivo == null || valorArquivo.isBlank() ? null : valorArquivo.trim();
    }

    private static Properties carregarPropriedades() {
        Properties propriedades = new Properties();
        Path arquivo = localizarArquivoConfiguracao();
        if (!Files.isRegularFile(arquivo)) {
            return propriedades;
        }

        try (Reader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            propriedades.load(leitor);
            System.out.println("Configuração carregada de: " + arquivo);
            return propriedades;
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Não foi possível ler o arquivo de configuração " + arquivo + ".", e);
        }
    }

    private static Path localizarArquivoConfiguracao() {
        Optional<String> comando = ProcessHandle.current().info().command();
        if (comando.isPresent()) {
            Path executavel = Paths.get(comando.get()).toAbsolutePath().normalize();
            String nomeExecutavel = executavel.getFileName().toString();
            if (!nomeExecutavel.equalsIgnoreCase("java.exe")
                    && !nomeExecutavel.equalsIgnoreCase("javaw.exe")
                    && !nomeExecutavel.equalsIgnoreCase("java")) {
                Path pastaAplicacao = executavel.getParent();
                if (pastaAplicacao != null) {
                    return pastaAplicacao.resolve(ARQUIVO_CONFIGURACAO);
                }
            }
        }
        return Paths.get(System.getProperty("user.dir"))
                .toAbsolutePath()
                .normalize()
                .resolve(ARQUIVO_CONFIGURACAO);
    }
}
