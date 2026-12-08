package com.ems.service;

import com.ems.entity.Event;
import com.ems.entity.EventStatus;
import com.ems.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiAssistantService {

    private final EventRepository eventRepository;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    public Map<String, String> generateEventDescription(String title, String category, String venueName) {
        String prompt = String.format(
                "Write a crisp, engaging 3-sentence event description for an event titled '%s' in the '%s' category at '%s'. Highlight key takeaways and networking value. Plain text only, no markdown asterisks.",
                title, category, venueName != null ? venueName : "our main venue"
        );

        String aiText = callGemini(prompt);
        if (aiText == null || aiText.isBlank()) {
            aiText = String.format(
                    "Join industry leaders and enthusiasts at %s for an immersive %s experience hosted at %s. " +
                    "Explore hands-on sessions, live demonstrations, and curated networking designed to spark new ideas. " +
                    "Reserve your pass early to secure your seat!",
                    title, category, venueName != null ? venueName : "our premier venue"
            );
        }
        return Map.of("description", aiText.trim());
    }

    public Map<String, String> recommendEvents(String userQuery) {
        List<Event> upcoming = eventRepository.findAll().stream()
                .filter(e -> e.getStatus() == EventStatus.UPCOMING && e.getAvailableSeats() > 0)
                .toList();

        if (upcoming.isEmpty()) {
            return Map.of("reply", "There are currently no upcoming events with open seats. Check back soon!");
        }

        String catalog = upcoming.stream()
                .map(e -> String.format("- %s (%s) in %s at %s | Price: INR %s | Seats left: %d | Starts: %s",
                        e.getTitle(), e.getCategory(), e.getVenue().getCity(), e.getVenue().getName(),
                        e.getTicketPrice(), e.getAvailableSeats(), e.getStartTime()))
                .collect(Collectors.joining("\n"));

        String prompt = "You are EventFlow AI Concierge. Based ONLY on this live event catalog:\n" +
                catalog + "\n\nAnswer the user's request concisely in 2-3 sentences (plain text only, no markdown asterisks) and recommend the best matching event(s): " + userQuery;

        String aiReply = callGemini(prompt);
        if (aiReply == null || aiReply.isBlank()) {
            String q = userQuery.toLowerCase();
            List<Event> matches = upcoming.stream()
                    .filter(e -> e.getTitle().toLowerCase().contains(q)
                            || e.getCategory().toLowerCase().contains(q)
                            || e.getVenue().getCity().toLowerCase().contains(q))
                    .toList();
            List<Event> picks = matches.isEmpty() ? upcoming.stream().limit(2).toList() : matches;
            String summary = picks.stream()
                    .map(e -> e.getTitle() + " (" + e.getVenue().getCity() + ", ₹" + e.getTicketPrice() + ")")
                    .collect(Collectors.joining(" and "));
            aiReply = "Based on live availability, I recommend checking out " + summary + ". Click Details on any card to lock your seats!";
        }
        return Map.of("reply", aiReply.trim());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private String callGemini(String prompt) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            System.err.println("[EventFlow AI] GEMINI_API_KEY is empty — using local fallback.");
            return null;
        }

        RestClient client = RestClient.create();
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "maxOutputTokens", 2048,
                        "temperature", 0.4
                )
        );

        List<String> models = List.of("gemini-3.5-flash-lite", "gemini-3.8-flash");
        for (String model : models) {
            try {
                Map res = client.post()
                        .uri("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + geminiApiKey.trim())
                        .header("Content-Type", "application/json")
                        .body(body)
                        .retrieve()
                        .body(Map.class);

                if (res != null && res.containsKey("candidates")) {
                    List candidates = (List) res.get("candidates");
                    Map firstCandidate = (Map) candidates.get(0);
                    Map content = (Map) firstCandidate.get("content");
                    List parts = (List) content.get("parts");
                    Map firstPart = (Map) parts.get(0);
                    return (String) firstPart.get("text");
                }
            } catch (Exception e) {
                System.err.println("[EventFlow AI] " + model + " failed: " + e.getMessage());
            }
        }
        return null;
    }
}