package org.project.spiti_valley.chat;
import java.security.Principal; import java.util.Map; import jakarta.validation.Valid; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size; import lombok.RequiredArgsConstructor; import org.springframework.messaging.handler.annotation.*; import org.springframework.security.core.Authentication; import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor public class ChatController {private final ChatService service;
 @GetMapping("/api/trips/{tripId}/chat/messages") public Map<String,Object> history(@PathVariable Long tripId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size,Authentication a){return service.history(tripId,page,size,a.getName());}
 @MessageMapping("/chat/{tripId}/send") public void send(@DestinationVariable Long tripId,@Valid @Payload ChatPayload p,Principal principal){service.send(tripId,p.content(),principal.getName());}
 public record ChatPayload(@NotBlank @Size(max=2000) String content){}
}
