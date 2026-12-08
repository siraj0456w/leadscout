package com.leadscout.ai;

import com.leadscout.lead.Lead;
import org.springframework.stereotype.Service;

/** Drafts a short, personalised first-contact message for a lead. */
@Service
public class OutreachService {

    private final GeminiClient gemini;

    public OutreachService(GeminiClient gemini) {
        this.gemini = gemini;
    }

    public String draft(Lead lead, String senderName) {
        String sender = (senderName == null || senderName.isBlank()) ? "[Your Name]" : senderName.trim();

        String prompt = """
                Write a short WhatsApp/email first-contact message (60-90 words) from %s, who offers
                "%s", to the owner of "%s", a %s in %s.

                Facts you may use: rating %s★ from %s Google reviews; website status: %s.
                Why they are a good fit: %s

                Rules: warm and specific, mention one concrete observation about their business,
                one clear benefit, and end with a low-pressure question. No subject line, no emojis,
                no made-up statistics or prices. Sign off with the sender's name.
                """.formatted(
                sender, lead.getOffering(), lead.getName(), nz(lead.getBusinessType()), nz(lead.getCity()),
                lead.getRating() == null ? "n/a" : lead.getRating(),
                lead.getReviewCount() == null ? 0 : lead.getReviewCount(),
                describeWebsite(lead.getWebsite()), nz(lead.getScoreReason()));

        return gemini.generate(prompt, false).orElseGet(() -> template(lead, sender));
    }

    /** Fallback used when no AI key is configured or the AI call fails. */
    String template(Lead lead, String sender) {
        String hook;
        int reviews = lead.getReviewCount() == null ? 0 : lead.getReviewCount();
        String kind = ScoringService.websiteKind(lead.getWebsite());

        if (reviews >= 30 && lead.getRating() != null) {
            hook = "I came across " + lead.getName() + " on Google. " + lead.getRating() + "★ from "
                    + reviews + " reviews is impressive; your customers clearly love you.";
        } else {
            hook = "I came across " + lead.getName() + " while looking at " + nz(lead.getBusinessType())
                    + " businesses in " + nz(lead.getCity()) + ".";
        }

        String gap = switch (kind) {
            case "none" -> "I noticed you don't have a website yet, so people searching online may be finding competitors first.";
            case "basic" -> "I noticed you're mainly on social media, and a proper website could help new customers find and trust you.";
            default -> "I had a few ideas that could help you get even more out of your online presence.";
        };

        return """
                Hi,

                %s %s

                I help local businesses with %s. Would you be open to a quick 10-minute chat this week? I'm happy to share a couple of free ideas either way.

                Thanks,
                %s""".formatted(hook, gap, lead.getOffering(), sender);
    }

    private static String describeWebsite(String website) {
        return switch (ScoringService.websiteKind(website)) {
            case "none" -> "no website";
            case "basic" -> "only a social media / basic page";
            default -> "has a website";
        };
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
