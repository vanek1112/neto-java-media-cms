package com.example.mediacms.content;

import com.example.mediacms.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContentTypeTest {

    @Test
    void fromStringIsCaseInsensitive() {
        assertThat(ContentType.fromString("article")).isEqualTo(ContentType.ARTICLE);
        assertThat(ContentType.fromString("VIDEO")).isEqualTo(ContentType.VIDEO);
        assertThat(ContentType.fromString(" Podcast ")).isEqualTo(ContentType.PODCAST);
    }

    @Test
    void fromStringRejectsUnknownValues() {
        assertThatThrownBy(() -> ContentType.fromString("book"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("book");
        assertThatThrownBy(() -> ContentType.fromString(" "))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ContentType.fromString(null))
                .isInstanceOf(BadRequestException.class);
    }
}
