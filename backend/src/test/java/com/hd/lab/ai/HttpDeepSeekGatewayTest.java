package com.hd.lab.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.common.BusinessException;
import com.hd.lab.config.DeepSeekProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpDeepSeekGatewayTest {

    @Test
    void missingApiKeyReturnsFriendlyBusinessError() {
        DeepSeekProperties properties = new DeepSeekProperties();
        properties.setApiKey("");
        HttpDeepSeekGateway gateway = new HttpDeepSeekGateway(properties, new ObjectMapper());

        assertThatThrownBy(() -> gateway.chat(List.of(new DeepSeekMessage("user", "hello"))))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("DEEPSEEK_API_KEY");
    }
}
