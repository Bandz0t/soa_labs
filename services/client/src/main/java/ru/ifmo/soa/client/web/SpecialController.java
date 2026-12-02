package ru.ifmo.soa.client.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.ifmo.soa.client.service.MusicBandApi;
import ru.ifmo.soa.client.service.ServiceCallException;

/** Специальные операции MusicBand Service: сумма участников, поиск по префиксу, уникальные фронтмены. */
@Controller
public class SpecialController {
    private final MusicBandApi api;

    public SpecialController(MusicBandApi api) {
        this.api = api;
    }

    @GetMapping("/special")
    public String special(@RequestParam(name = "op", required = false) String op,
                          @RequestParam(name = "prefix", required = false) String prefix, Model model) {
        model.addAttribute("op", op);
        model.addAttribute("prefix", prefix == null ? "" : prefix);
        try {
            if ("sum".equals(op)) {
                model.addAttribute("sum", api.participantsSum());
            } else if ("prefix".equals(op)) {
                model.addAttribute("found", api.searchByPrefix(prefix == null ? "" : prefix).musicBands);
            } else if ("frontmen".equals(op)) {
                model.addAttribute("frontMen", api.uniqueFrontMen().persons);
            }
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
        }
        return "special";
    }
}
