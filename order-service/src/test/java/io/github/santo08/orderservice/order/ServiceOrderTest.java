package io.github.santo08.orderservice.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ServiceOrderTest {

    private ServiceOrder order() {
        return new ServiceOrder("100-0001", "1200 Market St", ServiceOrderType.CONNECT, LocalDate.now());
    }

    @Test
    void startsRequestedAndCanBeCompleted() {
        ServiceOrder order = order();
        assertThat(order.getStatus()).isEqualTo(ServiceOrderStatus.REQUESTED);

        order.complete();
        assertThat(order.getStatus()).isEqualTo(ServiceOrderStatus.COMPLETED);
    }

    @Test
    void aCompletedOrderCannotBeCancelled() {
        ServiceOrder order = order();
        order.complete();

        assertThatThrownBy(order::cancel).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void aCancelledOrderCannotBeCompleted() {
        ServiceOrder order = order();
        order.cancel();

        assertThatThrownBy(order::complete).isInstanceOf(InvalidTransitionException.class);
    }
}
