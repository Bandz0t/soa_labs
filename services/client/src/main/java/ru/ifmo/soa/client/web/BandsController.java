package ru.ifmo.soa.client.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.ifmo.soa.client.model.MusicBand;
import ru.ifmo.soa.client.model.MusicBandList;
import ru.ifmo.soa.client.model.MusicGenre;
import ru.ifmo.soa.client.service.BandForm;
import ru.ifmo.soa.client.service.ListQuery;
import ru.ifmo.soa.client.service.MusicBandApi;
import ru.ifmo.soa.client.service.ServiceCallException;

import java.util.ArrayList;
import java.util.List;

@Controller
public class BandsController {
    private final MusicBandApi api;

    public BandsController(MusicBandApi api) {
        this.api = api;
    }

    @ModelAttribute
    public void common(Model model) {
        model.addAttribute("genres", MusicGenre.values());
        model.addAttribute("fields", ListQuery.FIELDS);
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/bands";
    }

    @GetMapping("/bands")
    public String list(@RequestParam MultiValueMap<String, String> params, Model model) {
        ListQuery q = ListQuery.from(params);
        model.addAttribute("q", q);
        model.addAttribute("serviceQuery", java.net.URLDecoder.decode(q.toServiceQuery(), java.nio.charset.StandardCharsets.UTF_8));
        try {
            MusicBandList result = api.list(q);
            model.addAttribute("result", result);
            model.addAttribute("pages", pageNumbers(result.page, result.totalPages));
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
        }
        return "bands";
    }

    @GetMapping("/bands/new")
    public String newForm(Model model) {
        model.addAttribute("form", new BandForm());
        model.addAttribute("mode", "create");
        return "band-form";
    }

    @PostMapping("/bands")
    public String create(@ModelAttribute("form") BandForm form, Model model, RedirectAttributes ra) {
        try {
            MusicBand created = api.create(form);
            ra.addFlashAttribute("notice", "Группа «" + created.name + "» создана, id = " + created.id + ".");
            return "redirect:/bands/" + created.id;
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
            model.addAttribute("mode", "create");
            model.addAttribute("sentXml", form.toXml());
            return "band-form";
        }
    }

    @GetMapping("/bands/{id}")
    public String view(@PathVariable String id, Model model) {
        try {
            model.addAttribute("band", api.get(id));
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
        }
        model.addAttribute("bandId", id);
        return "band";
    }

    @GetMapping("/bands/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        try {
            model.addAttribute("form", BandForm.of(api.get(id)));
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
            model.addAttribute("form", new BandForm());
        }
        model.addAttribute("mode", "edit");
        model.addAttribute("bandId", id);
        return "band-form";
    }

    @PostMapping("/bands/{id}")
    public String update(@PathVariable String id, @ModelAttribute("form") BandForm form, Model model, RedirectAttributes ra) {
        try {
            MusicBand updated = api.update(id, form);
            ra.addFlashAttribute("notice", "Группа «" + updated.name + "» обновлена.");
            return "redirect:/bands/" + updated.id;
        } catch (ServiceCallException e) {
            model.addAttribute("error", e.getError());
            model.addAttribute("mode", "edit");
            model.addAttribute("bandId", id);
            model.addAttribute("sentXml", form.toXml());
            return "band-form";
        }
    }

    @PostMapping("/bands/{id}/delete")
    public String delete(@PathVariable String id, RedirectAttributes ra) {
        try {
            api.delete(id);
            ra.addFlashAttribute("notice", "Группа с id = " + id + " удалена.");
        } catch (ServiceCallException e) {
            ra.addFlashAttribute("error", e.getError());
        }
        return "redirect:/bands";
    }

    /** Номера страниц для навигации: окно вокруг текущей. */
    static List<Integer> pageNumbers(int current, int total) {
        List<Integer> pages = new ArrayList<>();
        int from = Math.max(1, current - 3);
        int to = Math.min(total, current + 3);
        for (int i = from; i <= to; i++) {
            pages.add(i);
        }
        return pages;
    }
}
