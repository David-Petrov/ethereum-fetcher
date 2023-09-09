package tech.lime.eth.monads;

import java.util.Objects;
import java.util.function.Function;
public class Result<V, E extends Throwable> {
    private final V value;
    private final E error;

    private Result(V value, E error) {
        this.value = value;
        this.error = error;
    }

    public static <V, E extends Throwable> Result<V, E> err(E error) {
        return new Result<>(null, Objects.requireNonNull(error));
    }

    public static <V, E extends Throwable> Result<V, E> ok(V value) {
        return new Result<>(Objects.requireNonNull(value), null);
    }

    @Override
    public String toString() {
        return this.value == null ? String.format("Err: %s", error) : String.format("Ok: %s", value);
    }

    public boolean isOk() {
        return this.error == null;
    }

    public boolean isErr() {
        return !this.isOk();
    }

    public V unwrap() {
        if (this.isErr()) {
            throw new IllegalArgumentException("Tried to unwrap an error.");
        }

        return this.value;
    }

    public E getError() {
        return this.error;
    }

    public <U> Result<U, E> map(Function<V, U> f) {
        if (this.isErr()) {
            return Result.err(error);
        }

        return Result.ok(f.apply(value));
    }

    public <C> C elim(Function<V, C> ok_map, Function<E, C> err_map) {
        return this.isOk()
            ? ok_map.apply(this.value)
            : err_map.apply(this.error);
    }
}
