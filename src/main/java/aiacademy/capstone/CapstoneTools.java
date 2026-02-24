package aiacademy.capstone;

import org.springframework.ai.tool.annotation.Tool;

import java.time.LocalDate;
import java.util.List;

public class CapstoneTools {
   private final List<String> calledTools;

   public CapstoneTools(List<String> calledTools) {
      this.calledTools = calledTools;
   }

   @Tool(description = "Returns today's date")
   public String getCurrentDate() {
      calledTools.add("getCurrentDate()");
//      return LocalDate.now().toString();
      return "24.02.1861";
   }

   @Tool(description = "Returns the full name of the currently logged-in employee")
   public String getEmployeeName() {
      calledTools.add("getEmployeeName()");
      // Mocks a DB query: SELECT full_name FROM employees WHERE id = :currentUserId
      return "John Smith";
   }

   @Tool(description = "Returns the current age in years of a given IT asset (e.g. laptop, monitor, keyboard) for the current employee. Call this when the user asks about the age of their device or equipment.")
   public int getAssetAge(String assetType) {
      calledTools.add("getAssetAge(\"" + assetType + "\")");
      String normalized = assetType.toLowerCase();
      // normalize synonyms
      if (normalized.contains("laptop") || normalized.contains("computer") ||
               normalized.contains("notebook") || normalized.contains("pc"))
         normalized = "laptop";
      // Mocks a DB query
      return switch (normalized) {
         case "laptop"   -> 3;
         case "monitor"  -> 5;
         case "keyboard" -> 7;
         default         -> -1;
      };
   }
}
