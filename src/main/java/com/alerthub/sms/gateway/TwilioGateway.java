package com.alerthub.sms.gateway;

import com.alerthub.sms.config.TwilioConfig;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TwilioGateway {

    private final TwilioConfig twilioConfig;

    /**
     * Sends an SMS via Twilio.
     *
     * @return the Twilio message SID on success
     * @throws com.twilio.exception.ApiException on Twilio API failure
     */
    public String sendSms(String toNumber, String body) {
        Message message = Message.creator(
                new PhoneNumber(toNumber),
                new PhoneNumber(twilioConfig.getFromNumber()),
                body
        ).create();

        return message.getSid();
    }
}
