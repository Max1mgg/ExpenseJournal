package ua.expensetracker.util;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

/** Перевіряє екранування спеціальних і керівних символів для JSON. */
class JsonEscaperTest {
    /** Переконується, що рядок безпечно екранується для HTML script-контексту. */
    @Test void escapesScriptBreakingCharactersAndControls() {
        assertThat(JsonEscaper.escape("</script><b>&\u2028\n"))
                .isEqualTo("\\u003C/script\\u003E\\u003Cb\\u003E\\u0026\\u2028\\n");
    }
}
