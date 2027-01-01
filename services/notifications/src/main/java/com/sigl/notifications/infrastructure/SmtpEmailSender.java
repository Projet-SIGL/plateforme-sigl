package com.sigl.notifications.infrastructure;

import com.sigl.notifications.application.EmailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class SmtpEmailSender implements EmailSender {

  private static final String SUBJECT = "Plate-forme SIGL : nouvelle notification";

  private final JavaMailSender mailSender;
  private final EmailProperties properties;

  SmtpEmailSender(JavaMailSender mailSender, EmailProperties properties) {
    this.mailSender = mailSender;
    this.properties = properties;
  }

  @Override
  public void send(String address, String message, String link) {
    SimpleMailMessage mail = new SimpleMailMessage();
    mail.setFrom(properties.from());
    mail.setTo(address);
    mail.setSubject(SUBJECT);
    mail.setText(
        """
        Bonjour,

        %s

        Voir dans la plate-forme : %s

        Vous pouvez choisir les notifications reçues par courriel dans vos préférences : %s
        """
            .formatted(
                message,
                properties.frontendUrl() + link,
                properties.frontendUrl() + "/notifications/preferences"));
    mailSender.send(mail);
  }
}
