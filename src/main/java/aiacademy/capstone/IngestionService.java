package aiacademy.capstone;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class IngestionService implements CommandLineRunner {

   private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

   private static final List<Character> DEFAULT_PUNCTUATION_MARKS = List.of('.', '?', '!', '\n');

   private final VectorStore vectorStore;

   public IngestionService(VectorStore vectorStore) {
      this.vectorStore = vectorStore;
   }

   @Override
   public void run(String... args) throws Exception {
      var resources = new PathMatchingResourcePatternResolver().getResources("classpath:docs/*.pdf");
      TextSplitter textSplitter = new TokenTextSplitter(500, 100, 20, 100, true, DEFAULT_PUNCTUATION_MARKS);
      for (var resource : resources) {
         var docs = new TikaDocumentReader(resource).get();
         vectorStore.accept(textSplitter.apply(docs));
      }
      log.info("Ingested {} PDF documents into vector store", resources.length);
   }
}
