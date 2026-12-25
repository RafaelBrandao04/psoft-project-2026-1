package pt.psoft.g1.psoftg1.readermanagement.services;

/**
 * Strategy interface (driven port) representing a reader notification delivery channel (preserved from Projeto_1).
 */
public interface NotificationSender {

    void send(NotificationRequest request);

    String getChannelName();
}
