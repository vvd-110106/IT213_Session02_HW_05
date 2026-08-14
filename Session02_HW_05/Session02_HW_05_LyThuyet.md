# Bài 5: Kiến trúc & Code — Thiết kế Loosely Coupled

## 1. Mã nguồn lớp `FeedbackAnalysisService`

```java
package com.example.hybridai.service;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

@Service
public class FeedbackAnalysisService {

    // Khai báo Interface thay vì Implementation cụ thể
    private final ChatModel chatModel;

    // Inject qua Constructor (Best Practice của Spring)
    public FeedbackAnalysisService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public String analyzeFeedback(String feedbackText) {
        String promptString = "Hãy phân tích ý kiến khách hàng sau đây và cho biết cảm xúc tổng quan:\n" + feedbackText;
        
        // Gọi AI thông qua giao diện chung
        ChatResponse response = chatModel.call(new Prompt(promptString));
        
        // Trích xuất và trả về kết quả
        return response.getResult().getOutput().getContent();
    }
}
```

---

## 2. Giải thích tư duy kiến trúc Lập trình hướng giao diện (Programming to Interface)

Việc inject interface `ChatModel` thay vì các class cụ thể như `OllamaChatModel` hay `OpenAiChatModel` là minh chứng rõ nét cho tư duy **Loosely Coupled (Liên kết lỏng lẻo)**:

- **Nguyên lý Dependency Inversion (D trong SOLID):** Module cấp cao (`FeedbackAnalysisService`) không phụ thuộc vào module cấp thấp (Ollama hay OpenAI), mà cả hai đều phụ thuộc vào một abstraction (Interface `ChatModel`).
- **Open-Closed Principle (O trong SOLID):** Khi hệ thống cần chuyển đổi từ mô hình chạy Local sang Cloud, hoặc trong tương lai công ty muốn tích hợp thêm AWS Bedrock hay Anthropic Claude, chúng ta chỉ cần cấu hình lại cho Spring cung cấp một Implementation mới vào ApplicationContext. Đoạn code logic của `FeedbackAnalysisService` **hoàn toàn không cần phải sửa đổi một dòng nào**. Điều này giúp mã nguồn an toàn, dễ test và dễ mở rộng.

---

## 3. Giải pháp xử lý xung đột Bean (Ambiguous Bean Definition)

Khi khai báo cả 2 dependency starter (Ollama và OpenAI) trong `build.gradle`, Spring Boot auto-configuration sẽ cố gắng tạo cả 2 bean implement interface `ChatModel`. Khi `FeedbackAnalysisService` yêu cầu Spring inject `ChatModel`, Spring sẽ báo lỗi `NoUniqueBeanDefinitionException` vì không biết phải chọn bean nào.

Để giải quyết, có 2 cách phổ biến sử dụng Annotation trong Spring:

### Cách 1: Sử dụng `@Profile` (Khuyên dùng cho bài toán môi trường)
Đảm bảo rằng tại một thời điểm (khi chạy ứng dụng), chỉ có duy nhất 1 loại bean được khởi tạo dựa trên môi trường cấu hình:
*   Trong các file cấu hình hoặc class `@Configuration`, ta tách riêng Bean:
    *   Bean của Ollama được gắn annotation `@Profile("local")`.
    *   Bean của OpenAI được gắn annotation `@Profile("cloud")`.
*   Vì ứng dụng chỉ chạy với 1 profile active (`local` HOẶC `cloud`), Spring sẽ chỉ nạp duy nhất 1 bean tương ứng vào Context, tránh hoàn toàn lỗi trùng lặp. (Ở bài tập 4, Spring AI auto-configuration đã khéo léo dùng các properties `spring.profiles.active` để kích hoạt ngầm cơ chế này khi cấu hình hợp lý).

### Cách 2: Sử dụng `@Primary` hoặc `@Qualifier` (Khi cần tồn tại song song cả 2 model)
Nếu trong cùng một môi trường (ví dụ cùng ở Production), ta muốn hệ thống load cả 2 mô hình (Ollama xử lý data nhạy cảm, OpenAI xử lý câu hỏi phức tạp):
*   **Dùng `@Primary`:** Gắn `@Primary` lên Bean của một mô hình (ví dụ OpenAI). Khi Spring thấy 2 Bean, nó sẽ mặc định chọn Bean có `@Primary` để tiêm vào `FeedbackAnalysisService`.
*   **Dùng `@Qualifier`:** Tại vị trí inject, ta chỉ định đích danh tên Bean cần tiêm.
    ```java
    public FeedbackAnalysisService(@Qualifier("ollamaChatModel") ChatModel chatModel) {
        this.chatModel = chatModel;
    }
    ```
