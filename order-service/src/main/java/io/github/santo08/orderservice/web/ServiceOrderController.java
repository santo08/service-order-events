package io.github.santo08.orderservice.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.santo08.orderservice.order.ServiceOrder;
import io.github.santo08.orderservice.order.ServiceOrderService;
import io.github.santo08.orderservice.order.ServiceOrderStatus;
import io.github.santo08.orderservice.order.ServiceOrderType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/service-orders")
public class ServiceOrderController {

    private final ServiceOrderService service;

    public ServiceOrderController(ServiceOrderService service) {
        this.service = service;
    }

    @GetMapping
    public List<OrderDto> all() {
        return service.all().stream().map(OrderDto::from).toList();
    }

    @GetMapping("/{id}")
    public OrderDto one(@PathVariable Long id) {
        return OrderDto.from(service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto request(@Valid @RequestBody NewOrder body) {
        return OrderDto.from(service.request(body.accountNumber(), body.serviceAddress(), body.type(), body.scheduledFor()));
    }

    @PostMapping("/{id}/complete")
    public OrderDto complete(@PathVariable Long id) {
        return OrderDto.from(service.complete(id));
    }

    @PostMapping("/{id}/cancel")
    public OrderDto cancel(@PathVariable Long id) {
        return OrderDto.from(service.cancel(id));
    }

    public record NewOrder(
            @NotBlank @Pattern(regexp = "\\d{3}-\\d{4}", message = "must look like 100-0001") String accountNumber,
            @NotBlank String serviceAddress,
            @NotNull ServiceOrderType type,
            @NotNull @FutureOrPresent LocalDate scheduledFor) {
    }

    public record OrderDto(Long id, String accountNumber, String serviceAddress, ServiceOrderType type,
                           ServiceOrderStatus status, LocalDate scheduledFor) {
        static OrderDto from(ServiceOrder o) {
            return new OrderDto(o.getId(), o.getAccountNumber(), o.getServiceAddress(), o.getType(), o.getStatus(),
                    o.getScheduledFor());
        }
    }
}
