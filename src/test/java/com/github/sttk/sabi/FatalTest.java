package com.github.sttk.sabi;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.UndeclaredThrowableException;
import org.junit.jupiter.api.Test;

public class FatalTest {
  private FatalTest() {}

  @Test
  void error_of_Error() {
    Throwable t0 = new Error("abc");
    try {
      throw Fatal.throwable(t0);
    } catch (Throwable t1) {
      assertThat(t0 == t1).isTrue();
    }
  }

  @Test
  void error_of_RuntimeException() {
    Throwable t0 = new RuntimeException("abc");
    try {
      throw Fatal.throwable(t0);
    } catch (Throwable t1) {
      assertThat(t0 == t1).isTrue();
    }
  }

  @Test
  void error_of_Throwable() {
    Throwable t0 = new Throwable("abc");
    try {
      throw Fatal.throwable(t0);
    } catch (Throwable t1) {
      assertThat(t1.getClass() == UndeclaredThrowableException.class).isTrue();
      assertThat(t1.getCause() == t0).isTrue();
      assertThat(UndeclaredThrowableException.class.cast(t1).getUndeclaredThrowable() == t0)
          .isTrue();
    }
  }
}
