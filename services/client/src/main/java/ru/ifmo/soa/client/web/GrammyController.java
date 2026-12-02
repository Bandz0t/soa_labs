package ru.ifmo.soa.client.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.ifmo.soa.client.model.MusicGenre;
import ru.ifmo.soa.client.service.MusicBandApi;
import ru.ifmo.soa.client.service.ServiceCallException;

/** Операции Grammy Service. */
@Controller
public class GrammyController {
    private final MusicBandApi api;

    public GrammyController(MusicBandApi api) {
        this.api = api;
    }

    @GetMapping("/grammy")
    public String page(@RequestParam(name = "bandId", required = false) String bandId, Model model) {
        model.addAttribute("genres", MusicGenre.values());
        model.addAttribute("bandId", bandId == null ? "" : bandId);
        return "grammy";
    }

    @PostMapping("/grammy/remove")
    public String remove(@RequestParam("bandId") String bandId, Model model) {
        model.addAttribute("genres", MusicGenre.values());
        model.addAttribute("bandId", bandId);
        try {
            model.addAttribute("updated", api.removeParticipant(bandId));
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
        }
        return "grammy";
    }

    @PostMapping("/grammy/reward")
    public String reward(@RequestParam("bandId") String bandId, @RequestParam("genre") String genre, Model model) {
        model.addAttribute("genres", MusicGenre.values());
        model.addAttribute("bandId", bandId);
        model.addAttribute("genre", genre);
        try {
            model.addAttribute("award", api.reward(bandId, genre));
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
        }
        return "grammy";
    }
}
