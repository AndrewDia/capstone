package aiacademy.capstone;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
public class ChatController {

   private static final Logger log = LoggerFactory.getLogger(ChatController.class);

   private final ChatClient chatClient;
   private final FactCheckingEvaluator factChecker;
   private final RelevancyEvaluator relevancyEvaluator;

   public ChatController(ChatClient.Builder builder, PgVectorStore vectorStore) {
      this.chatClient = builder
              .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore)
                      .searchRequest(SearchRequest.builder().similarityThreshold(0.75d).build())
                      .build())
              .build();
      this.factChecker = FactCheckingEvaluator.builder(builder).build();
      this.relevancyEvaluator = new RelevancyEvaluator(builder);
   }

   public record ChatRequest(String message) {}
   public record ChatResult(String answer, List<String> toolsUsed, boolean fromDocs) {}
   public record EvalRequest(String question, String answer) {}
   public record EvalResult(int accuracy, int relevance, int clarity, String feedback, boolean factCheck, boolean relevancy) {}

   @GetMapping("/documents/{filename}")
   public ResponseEntity<Resource> serveDoc(@PathVariable String filename) {
      Resource resource = new ClassPathResource("docs/" + filename);
      return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(resource);
   }

   @GetMapping("/documents")
   public List<String> documents() throws Exception {
      return Arrays.stream(new PathMatchingResourcePatternResolver().getResources("classpath:docs/*.pdf"))
              .map(r -> r.getFilename())
              .toList();
   }

   @GetMapping("/")
   public org.springframework.web.servlet.ModelAndView index() {
      return new org.springframework.web.servlet.ModelAndView("forward:/index.html");
   }

   @PostMapping("/evaluate")
   public EvalResult evaluate(@RequestBody EvalRequest request) {
      String prompt = """
              Evaluate the following AI answer to the given question.
              Today's date is %s. Use this to verify any date-related answers.
              Respond ONLY with a JSON object with fields: accuracy (1-5), relevance (1-5), clarity (1-5), feedback (one sentence).
              Question: %s
              Answer: %s
              """.formatted(java.time.LocalDate.now(), request.question(), request.answer());
      String json = chatClient.prompt().user(prompt).call().content();
      int accuracy  = extractScore(json, "accuracy");
      int relevance = extractScore(json, "relevance");
      int clarity   = extractScore(json, "clarity");
      java.util.regex.Matcher fm = java.util.regex.Pattern
              .compile("\"feedback\"\\s*:\\s*\"([^\"]+)\"")
              .matcher(json);
      String feedback = fm.find() ? fm.group(1) : "No feedback";

      log.info("Evaluating question: {}", request.question());
      var evalRequest = new EvaluationRequest(request.question(), request.answer());
      return new EvalResult(accuracy, relevance, clarity, feedback,
              factChecker.evaluate(evalRequest).isPass(),
              relevancyEvaluator.evaluate(evalRequest).isPass());
   }

   private int extractScore(String json, String field) {
      try {
         java.util.regex.Matcher m = java.util.regex.Pattern
                 .compile("\"" + field + "\"\\s*:\\s*(\\d+)")
                 .matcher(json);
         return m.find() ? Integer.parseInt(m.group(1)) : -1;
      } catch (NumberFormatException e) { return -1; }
   }

   @PostMapping("/chat")
   public ChatResult chat(@RequestBody ChatRequest request) {
      List<String> calledTools = new ArrayList<>();
      CapstoneTools tools = new CapstoneTools(calledTools);
      ChatResponse aiResponse = chatClient.prompt()
              .system("You are a company IT assistant. When a user asks about replacing or upgrading a device, always call tool to check how old it is before answering. Always prefer information from company policy documents over general knowledge.")
              .user(request.message())
              .tools(tools)
              .call()
              .chatResponse();
      boolean fromDocs = aiResponse.getMetadata().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS) instanceof List<?> docs && !docs.isEmpty();
      return new ChatResult(aiResponse.getResult().getOutput().getText(), calledTools, fromDocs);
   }
}
