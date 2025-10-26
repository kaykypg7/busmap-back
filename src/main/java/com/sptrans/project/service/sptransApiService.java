package com.sptrans.project.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Optional;

@Service
public class sptransApiService {

    private final WebClient webClient;
    private final String baseUrl = "http://api.olhovivo.sptrans.com.br/v2.1"; // url sptrans

    @Value("${sptrans.api.token}")
    private String apiToken;

    private Optional<String> sessionCookie = Optional.empty();

    public sptransApiService() {
        this.webClient = WebClient.create(baseUrl);
    }

     // Realiza login na API da SPTrans

    public Mono<Boolean> login() {
        System.out.println("🔐 Realizando login na API SPTrans...");
        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/Login/Autenticar")
                        .queryParam("token", apiToken)
                        .build())
                .retrieve()
                .toBodilessEntity()
                .doOnSuccess(response -> {
                    this.sessionCookie = Optional.ofNullable(response.getHeaders().getFirst("Set-Cookie"));
                    if (sessionCookie.isPresent()) {
                        System.out.println("✅ Login bem-sucedido! Cookie de sessão obtido.");
                    } else {
                        System.err.println("⚠️ Login bem-sucedido, mas o cookie de sessão não foi encontrado.");
                    }
                })
                .map(response -> response.getStatusCode().is2xxSuccessful())
                .doOnError(error -> System.err.println("❌ Erro no login: " + error.getMessage()));
    }

    /**
     * Busca linhas de ônibus pelo termo
     * @param termoDeBusca Termo para buscar (ex: "8000")
     */
    public Mono<String> buscarLinhas(String termoDeBusca) {
        System.out.println("🔍 Buscando linhas para termo: " + termoDeBusca);

        if (sessionCookie.isEmpty()) {
            System.out.println("🔐 Sessão não ativa, realizando login primeiro...");
            return login().flatMap(sucesso -> {
                if (Boolean.TRUE.equals(sucesso)) {
                    return fazerRequisicaoBuscarLinhas(termoDeBusca);
                } else {
                    return Mono.error(new IllegalStateException("Falha na autenticação da API."));
                }
            });
        }

        return fazerRequisicaoBuscarLinhas(termoDeBusca);
    }

    /**
     * 🚌 NOVO MÉTODO: Busca posições dos ônibus de uma linha específica
     * @param codigoLinha Código da linha (ex: "8000-10")
     */
    public Mono<String> buscarPosicoes(String codigoLinha) {
        System.out.println("📍 Buscando posições para linha: " + codigoLinha);

        if (sessionCookie.isEmpty()) {
            System.out.println("🔐 Sessão não ativa, realizando login primeiro...");
            return login().flatMap(sucesso -> {
                if (Boolean.TRUE.equals(sucesso)) {
                    return fazerRequisicaoBuscarPosicoes(codigoLinha);
                } else {
                    return Mono.error(new IllegalStateException("Falha na autenticação da API."));
                }
            });
        }

        return fazerRequisicaoBuscarPosicoes(codigoLinha);
    }

    /**
     * Busca a linha pelo termo e depois busca as posições
     * extrai o código correto (cl) e então busca as posições
     */
    public Mono<String> buscarPosicoesInteligente(String termo) {
        System.out.println("🔍 Busca de posições para termo: " + termo);

        return buscarLinhas(termo)
                .flatMap(linhasJson -> {
                    System.out.println("📋 Linhas encontradas, analisando JSON...");

                    // Extrair o primeiro código de linha (cl) do JSON
                    try {
                        // Procurar pelo campo "cl": seguido de um número
                        int clIndex = linhasJson.indexOf("\"cl\":");
                        if (clIndex == -1) {
                            return Mono.error(new IllegalStateException("Nenhuma linha encontrada para o termo: " + termo));
                        }

                        int startIndex = clIndex + 5; // Pular "cl":
                        // Encontrar o próximo espaço, vírgula ou }
                        int endIndex = linhasJson.indexOf(",", startIndex);
                        if (endIndex == -1) {
                            endIndex = linhasJson.indexOf("}", startIndex);
                        }

                        String codigoLinha = linhasJson.substring(startIndex, endIndex).trim();
                        System.out.println("✅ Código da linha extraído: " + codigoLinha);

                        // Agora buscar as posições usando o código correto
                        return fazerRequisicaoBuscarPosicoes(codigoLinha);

                    } catch (Exception e) {
                        System.err.println("❌ Erro ao extrair código da linha: " + e.getMessage());
                        return Mono.error(new IllegalStateException("Erro ao processar resposta da busca de linhas"));
                    }
                });
    }

    // Verifica se a sessão ainda está ativa
    public Mono<Boolean> verificarStatus() {
        return Mono.just(sessionCookie.isPresent());
    }

    private Mono<String> fazerRequisicaoBuscarLinhas(String termoDeBusca) {
        System.out.println("📡 Fazendo requisição para /Linha/Buscar com termo: " + termoDeBusca);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/Linha/Buscar")
                        .queryParam("termosBusca", termoDeBusca)
                        .build())
                .header("Cookie", sessionCookie.orElse(""))
                .retrieve()
                .bodyToMono(String.class)
                .doOnSuccess(response -> {
                    System.out.println("✅ Linhas encontradas: " + (response.length() > 100 ?
                            response.substring(0, 100) + "..." : response));
                })
                .doOnError(error -> {
                    System.err.println("❌ Erro na busca de linhas: " + error.getMessage());
                    if (error.getMessage() != null &&
                        (error.getMessage().contains("401") || error.getMessage().contains("Unauthorized"))) {
                        this.sessionCookie = Optional.empty();
                        System.out.println("🔐 Sessão expirada, é necessário reautenticar");
                    }
                })
                .onErrorResume(e -> {
                    if (e.getMessage() != null && e.getMessage().contains("401")) {
                        System.out.println("🔄 Tentando reautenticar e buscar novamente...");
                        return login().flatMap(sucesso -> {
                            if (Boolean.TRUE.equals(sucesso)) {
                                return fazerRequisicaoBuscarLinhas(termoDeBusca);
                            }
                            return Mono.error(e);
                        });
                    }
                    return Mono.error(e);
                });
    }

    private Mono<String> fazerRequisicaoBuscarPosicoes(String codigoLinha) {
        System.out.println("📡 Fazendo requisição para /Posicao/Linha");
        System.out.println("   Código recebido: " + codigoLinha);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/Posicao/Linha")
                        .queryParam("codigoLinha", codigoLinha)
                        .build())
                .header("Cookie", sessionCookie.orElse(""))
                .retrieve()
                .bodyToMono(String.class)
                .doOnSuccess(response -> {
                    System.out.println("✅ Resposta da API:");
                    System.out.println("   Tamanho: " + response.length() + " caracteres");
                    System.out.println("   Conteúdo: " + response);

                    // Verificar se a resposta contém dados de posição
                    if (response.contains("\"vs\":")) {
                        System.out.println("   ✅ Resposta contém array de veículos (vs)");
                    } else if (response.contains("\"l\":")) {
                        System.out.println("   ✅ Resposta contém array de linhas (l)");
                    } else {
                        System.out.println("   ⚠️ Resposta vazia ou sem posições");
                    }
                })
                .doOnError(error -> {
                    System.err.println("❌ Erro na busca de posições: " + error.getMessage());
                    if (error.getMessage() != null &&
                        (error.getMessage().contains("401") || error.getMessage().contains("Unauthorized"))) {
                        this.sessionCookie = Optional.empty();
                        System.out.println("🔐 Sessão expirada, é necessário reautenticar");
                    }
                })
                .onErrorResume(e -> {
                    if (e.getMessage() != null && e.getMessage().contains("401")) {
                        System.out.println("🔄 Tentando reautenticar e buscar novamente...");
                        return login().flatMap(sucesso -> {
                            if (Boolean.TRUE.equals(sucesso)) {
                                return fazerRequisicaoBuscarPosicoes(codigoLinha);
                            }
                            return Mono.error(e);
                        });
                    }
                    return Mono.error(e);
                });
    }


    public Mono<Boolean> reautenticarSeNecessario() {
        if (sessionCookie.isEmpty()) {
            System.out.println("🔄 Reautenticando...");
            return login();
        }
        return Mono.just(true);
    }

    public Mono<String> testarConexao() {
        return login()
                .map(sucesso -> sucesso ? "Conexão OK" : "Falha na conexão")
                .onErrorReturn("Erro na conexão");
    }
}