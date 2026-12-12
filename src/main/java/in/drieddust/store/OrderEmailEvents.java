package in.drieddust.store;

import in.drieddust.store.ApiModels.CustomerOrder;

record OrderCreatedEvent(String email, CustomerOrder order) {}

record OrderStatusChangedEvent(String email, CustomerOrder order) {}
