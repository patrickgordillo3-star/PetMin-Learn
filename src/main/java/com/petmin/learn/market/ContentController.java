package com.petmin.learn.market;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequestMapping({"/admin/contenido", "/contenido"})
public class ContentController {
 private final ContentService content;public ContentController(ContentService c){content=c;}
 @GetMapping public String view(Model model){model.addAttribute("courses",content.courses());model.addAttribute("topics",content.topics());return "contenido";}
 @PostMapping("/cursos") public String course(@RequestParam String name,RedirectAttributes flash){return save(()->content.createCourse(name),flash);}
 @PostMapping("/temas") public String topic(@RequestParam Long courseId,@RequestParam String name,RedirectAttributes flash){return save(()->content.createTopic(courseId,name),flash);}
 @PostMapping("/subtemas") public String subtopic(@RequestParam Long topicId,@RequestParam String name,RedirectAttributes flash){return save(()->content.createSubtopic(topicId,name),flash);}
 private String save(Runnable action,RedirectAttributes flash){try{action.run();flash.addFlashAttribute("notice","Contenido guardado.");}catch(IllegalArgumentException e){flash.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/contenido";}
}
