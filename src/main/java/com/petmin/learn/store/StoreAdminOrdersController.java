package com.petmin.learn.store;

import java.security.Principal;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/ordenes")
class StoreAdminOrdersController {
    private final PurchaseOrderRepository orders;
    private final StoreService store;

    StoreAdminOrdersController(PurchaseOrderRepository orders, StoreService store) {
        this.orders = orders;
        this.store = store;
    }

    @GetMapping
    String list(@RequestParam(defaultValue = "true") boolean pendientes,
                @RequestParam(defaultValue = "0") int page, Model model) {
        var pageable = PageRequest.of(Math.max(0, page), 20);
        var result = pendientes ? orders.findByModeAndStatusOrderByCreatedAtDescIdDesc("DEMO", "PENDING", pageable)
                : orders.findAllByOrderByCreatedAtDescIdDesc(pageable);
        model.addAttribute("ordenes", result);
        model.addAttribute("soloPendientes", pendientes);
        model.addAttribute("simulacion", store.demoEnabled());
        return "store/orders";
    }

    @PostMapping("/{id}/revisar")
    String review(@PathVariable String id, @RequestParam boolean aprobar, Principal administrator,
                  RedirectAttributes flash) {
        try {
            store.reviewDemo(administrator.getName(), id, aprobar);
            flash.addFlashAttribute("notice", aprobar ? "Orden aprobada. El paquete está en la biblioteca del cliente."
                    : "Orden rechazada.");
        } catch (ResponseStatusException problem) {
            flash.addFlashAttribute("error", problem.getReason());
        } catch (IllegalArgumentException conflict) {
            flash.addFlashAttribute("error", conflict.getMessage());
        }
        return "redirect:/admin/ordenes";
    }
}
