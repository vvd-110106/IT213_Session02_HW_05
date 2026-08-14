package com.example.hybridai.service;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

@Service
public class FeedbackAnalysisService {

    private final ChatModel chatModel;

    // Inject interface ChatModel thông qua constructor
    // Điều này thể hiện tính Loosely Coupled vì ta không trói buộc vào Ollama hay OpenAI
    public FeedbackAnalysisService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public String analyzeFeedback(String feedbackText) {
        String promptText = "Hãy phân tích ý kiến khách hàng sau đây và phân loại cảm xúc (Tích cực/Tiêu cực/Trung lập):\n" + feedbackText;
        ChatResponse response = chatModel.call(new Prompt(promptText));
        return response.getResult().getOutput().getContent();
    }
}
