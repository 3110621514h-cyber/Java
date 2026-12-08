package edu.lab.cms.web;

import edu.lab.cms.common.CmsError;
import edu.lab.cms.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常统一处理器：将业务异常、数据库约束冲突、入参校验失败及连接异常
 * 统一转换为标准 Result JSON 响应，避免向前端泄露底层堆栈。
 */
@RestControllerAdvice
public class DatabaseAdvice {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseAdvice.class);

    /** 业务主动抛出的 CmsError（400/401/403/404/409）。 */
    @ExceptionHandler(CmsError.class)
    public ResponseEntity<Result<Void>> business(CmsError error) {
        return ResponseEntity.status(error.getStatus()).body(new Result<>(error.getStatus(), error.getMessage(), null));
    }

    /** 唯一键冲突、外键引用拦截或并发冲突统一映射为 HTTP 409。 */
    @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public Result<Void> conflict() {
        return new Result<>(409, "数据冲突，请检查重复字段或刷新后重试", null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> unreadable() {
        return new Result<>(400, "请求体不能为空，且必须使用正确的 JSON 格式", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> invalidType(MethodArgumentTypeMismatchException error) {
        return new Result<>(400, "参数格式错误：" + error.getName(), null);
    }

    /** 数据库不可达或 SQL 执行异常统一映射为 HTTP 503 并记录详细错误日志。 */
    @ExceptionHandler({DataAccessException.class, CannotCreateTransactionException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Result<Void> databaseUnavailable(RuntimeException error) {
        LOG.error("Database request failed", error);
        return new Result<>(503, "数据库暂不可用", null);
    }

    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> invalidQuery(BindException error) {
        FieldError field = error.getFieldError();
        if (field == null) {
            return new Result<>(400, "参数校验失败", null);
        }
        String message = field.isBindingFailure()
                ? "参数格式错误：" + field.getField()
                : field.getDefaultMessage();
        return new Result<>(400, message, null);
    }
}
