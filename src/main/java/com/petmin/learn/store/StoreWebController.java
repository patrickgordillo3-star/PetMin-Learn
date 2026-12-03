package com.petmin.learn.store;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.repository.PreguntaRepository;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Value;
@Controller
public class StoreWebController {
 private final StoreService store;private final PreguntaRepository questions;
 @org.springframework.beans.factory.annotation.Autowired private com.petmin.learn.market.ContentService content;
 private final String project;private final String apiKey;private final MercadoPagoCheckout checkout;
 public StoreWebController(StoreService s,PreguntaRepository q,MercadoPagoCheckout checkout,@Value("${petmin.firebase.project-id:petmin-eb99b}")String p,@Value("${petmin.firebase.web-api-key:}")String key){store=s;questions=q;this.checkout=checkout;project=p;apiKey=key;}
 @GetMapping({"/admin/paquetes", "/paquetes"}) public String admin(Model model){
  model.addAttribute("topics",content.topics());model.addAttribute("packages",store.catalog());model.addAttribute("questions",questions.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA));
  return "store/admin";
 }
 @PostMapping({"/admin/paquetes", "/paquetes"}) public String create(@RequestParam String name,@RequestParam(defaultValue="")String description,@RequestParam BigDecimal price,@RequestParam String currency,@RequestParam Long topicId,RedirectAttributes flash){
  try{store.createTopicPackage(topicId,name,description,price,currency);flash.addFlashAttribute("notice","Paquete de prueba creado. Su contenido queda guardado como una versión estable.");}
  catch(IllegalArgumentException e){flash.addFlashAttribute("error",e.getMessage());}
  return "redirect:/admin/paquetes";
 }
 @GetMapping({"/", "/tienda"}) public String shop(Model model){model.addAttribute("demo",store.demoEnabled());return "store/shop";}
 @GetMapping("/api/v1/public/config") @ResponseBody public Map<String,Object> config(){
  return Map.of("projectId",project,"apiKey",apiKey,"authDomain",project+".firebaseapp.com","demoEnabled",store.demoEnabled(),"mercadoPagoTestEnabled",!store.demoEnabled()&&checkout.configured(),"marketplaceVersion",2,"freeQuestions",45,"packageQuestions",150);
 }
}
