package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.Notification;

public interface NotificationRepository {

    void save(Notification notification);
}
