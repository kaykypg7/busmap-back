package com.sptrans.project.Controller;
import com.sptrans.project.service.sptransApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RequestMapping("/api")
@RestController
@CrossOrigin(origins = "https://busmap-front.onrender.com")
public class Controller {

    private final sptransApiService sptransApiService;
    public Controller(sptransApiService sptransApiService){
        this.sptransApiService = sptransApiService;
    }

    @GetMapping("/login")
    public Mono<Boolean> login() {
        return sptransApiService.login();
    }
    /**
     * Endpoint para buscar linhas
     * Exemplo: GET /api/linhas?termo=8000
     */
    @GetMapping("/linhas")
    public Mono<ResponseEntity<String>> buscarLinhas(@RequestParam String termo) {
        System.out.println("🔍 Recebida requisição para buscar linhas: " + termo);
        return sptransApiService.buscarLinhas(termo)
                .map(ResponseEntity::ok)
                .onErrorResume(e -> {
                    System.err.println("❌ Erro ao buscar linhas: " + e.getMessage());
                    return Mono.just(ResponseEntity.badRequest().body(e.getMessage()));
                });
    }
    /**
     *  ENDPOINT -  Busca posicoes dos ônibus de uma linha específica
     *  GET /api/Posicao/Linha?codigoLinha=8000
     *  GET /api/Posicao/Linha?codigoLinha=8000-10 (será extraído apenas "8000")
     */
    @GetMapping("/Posicao/Linha")
    public Mono<ResponseEntity<String>> buscarPosicoes(@RequestParam String codigoLinha) {
        System.out.println("📍 Controller: Recebida requisição para buscar posições da linha: " + codigoLinha);
        return sptransApiService.buscarPosicoes(codigoLinha)
                .map(response -> {
                    System.out.println("✅ Controller: Retornando resposta com " + response.length() + " caracteres");
                    return ResponseEntity.ok(response);
                })
                .onErrorResume(e -> {
                    System.err.println("❌ Controller: Erro ao buscar posições: " + e.getMessage());
                    e.printStackTrace();
                    return Mono.just(ResponseEntity.badRequest().body("{\"erro\": \"" + e.getMessage() + "\"}"));
                });
    }

    @GetMapping("/test")
    public Mono<ResponseEntity<String>> testar() {
        return Mono.just(ResponseEntity.ok("{ \"status\": \"Backend funcionando!\", \"timestamp\": \"" +
                java.time.LocalDateTime.now() + "\" }"));
    }

    // verificar
    @GetMapping("/status")
    public Mono<ResponseEntity<String>> verificarStatus() {
        return sptransApiService.verificarStatus()
                .map(status -> ResponseEntity.ok("{ \"autenticado\": " + status + ", \"timestamp\": \"" +
                        java.time.LocalDateTime.now() + "\" }"))
                .onErrorResume(e -> Mono.just(ResponseEntity.badRequest().body(
                        "{ \"erro\": \"" + e.getMessage() + "\" }")));
    }
}