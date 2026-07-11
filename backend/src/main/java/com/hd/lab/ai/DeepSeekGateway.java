package com.hd.lab.ai;

import com.hd.lab.ai.dto.AiChatResponse;

import java.util.List;

public interface DeepSeekGateway {

    AiChatResponse chat(List<DeepSeekMessage> messages);
}
