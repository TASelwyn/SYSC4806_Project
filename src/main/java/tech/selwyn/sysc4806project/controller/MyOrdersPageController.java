
package tech.selwyn.sysc4806project.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the order history page for logged-in customers.
 */
@Controller
public class MyOrdersPageController {

    /**
     * Displays the My Orders page.
     *
     * @return The order history Thymeleaf template.
     */
    @GetMapping("/my-orders")
    public String showMyOrders() {
        return "orders/history";
    }
}
