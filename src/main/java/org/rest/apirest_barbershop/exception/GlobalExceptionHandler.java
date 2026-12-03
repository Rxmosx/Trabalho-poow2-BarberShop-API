package org.rest.apirest_barbershop.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.rest.apirest_barbershop.dto.erro.ErroResponseDTO;
import org.rest.apirest_barbershop.dto.erro.ErroValidacaoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduz excecoes em respostas HTTP com o mesmo formato. Qualquer excecao do Spring MVC
 * que nao esteja mapeada aqui cairia no fallback de 500, entao os erros de cliente
 * (400, 404, 405, 415) sao tratados um a um.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ---- 400 -----------------------------------------------------------------

    // corpo da requisicao invalido (@Valid nos DTOs de entrada)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroValidacaoDTO> handleValidacao(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError erro : ex.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(erro.getField(), erro.getDefaultMessage());
        }

        ErroValidacaoDTO body = new ErroValidacaoDTO(
                HttpStatus.BAD_REQUEST.value(),
                "Erro de validacao",
                campos,
                request.getRequestURI(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // JSON malformado ou com tipo errado (ex.: "valor": "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponseDTO> handleCorpoIlegivel(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.BAD_REQUEST, "Corpo da requisição ausente ou malformado", request);
    }

    // /api/servicos/abc em vez de um numero
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponseDTO> handleTipoParametro(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.BAD_REQUEST,
                "Valor inválido para o parâmetro '" + ex.getName() + "'", request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResponseDTO> handleParametroAusente(
            MissingServletRequestParameterException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.BAD_REQUEST,
                "O parâmetro '" + ex.getParameterName() + "' é obrigatório", request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErroResponseDTO> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // ---- 401 / 403 -------------------------------------------------------------

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResponseDTO> handleCredenciaisInvalidas(
            CredenciaisInvalidasException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    // chegam aqui via SecurityFailureHandler (entry point e access denied handler)
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErroResponseDTO> handleNaoAutenticado(
            AuthenticationException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.UNAUTHORIZED, "Autenticação necessária", request);
    }

    @ExceptionHandler({AccessDeniedException.class, AcessoNegadoException.class})
    public ResponseEntity<ErroResponseDTO> handleAcessoNegado(
            RuntimeException ex, HttpServletRequest request) {
        String mensagem = ex instanceof AcessoNegadoException
                ? ex.getMessage()
                : "Você não tem permissão para acessar este recurso";
        return montarResposta(HttpStatus.FORBIDDEN, mensagem, request);
    }

    // ---- 404 / 405 / 415 -----------------------------------------------------

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponseDTO> handleRecursoNaoEncontrado(
            RecursoNaoEncontradoException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    // rota que nao existe
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroResponseDTO> handleRotaInexistente(
            NoResourceFoundException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.NOT_FOUND, "Recurso não encontrado", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponseDTO> handleMetodoNaoSuportado(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.METHOD_NOT_ALLOWED,
                "Método " + ex.getMethod() + " não suportado para este recurso", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErroResponseDTO> handleMediaTypeNaoSuportado(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type não suportado", request);
    }

    // ---- 409 / 422 -------------------------------------------------------------

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ErroResponseDTO> handleConflito(
            ConflitoException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // FK, unique ou not null violados no banco (ex.: excluir servico que tem agendamentos)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponseDTO> handleIntegridade(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Violacao de integridade em {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return montarResposta(HttpStatus.CONFLICT,
                "A operação conflita com dados existentes (registro duplicado ou em uso)", request);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponseDTO> handleRegraNegocio(
            RegraNegocioException ex, HttpServletRequest request) {
        return montarResposta(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), request);
    }

    // ---- 500 -------------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponseDTO> handleGenerico(
            Exception ex, HttpServletRequest request) {
        log.error("Erro nao tratado em {}", request.getRequestURI(), ex);
        return montarResposta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno no servidor", request);
    }

    private ResponseEntity<ErroResponseDTO> montarResposta(
            HttpStatus status, String mensagem, HttpServletRequest request) {

        ErroResponseDTO body = new ErroResponseDTO(
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                request.getRequestURI(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(status).body(body);
    }
}
