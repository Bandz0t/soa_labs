package ru.ifmo.soa.musicband.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.ifmo.soa.musicband.model.MusicBand;
import ru.ifmo.soa.musicband.model.MusicBandInput;
import ru.ifmo.soa.musicband.model.MusicBandListResponse;
import ru.ifmo.soa.musicband.model.MusicBandPrefixSearchResponse;
import ru.ifmo.soa.musicband.model.ParticipantsSumResponse;
import ru.ifmo.soa.musicband.model.UniqueFrontMenResponse;
import ru.ifmo.soa.musicband.repo.BandQuery;
import ru.ifmo.soa.musicband.repo.BandRepository;

import java.net.URI;

@RestController
@RequestMapping(value = "/bands", produces = MediaType.APPLICATION_XML_VALUE)
public class BandController {
    private final BandRepository repo;

    public BandController(BandRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    public ResponseEntity<MusicBand> create(@RequestBody(required = false) MusicBandInput input) {
        BandValidator.validate(input);
        MusicBand created = repo.create(input);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/bands/{id}").buildAndExpand(created.id).toUri();
        return ResponseEntity.created(URI.create(location.getRawPath())).body(created);
    }

    @GetMapping
    public MusicBandListResponse list(HttpServletRequest request) {
        BandQuery q = BandQuery.parse(request.getParameterMap());
        long total = repo.count(q);
        MusicBandListResponse r = new MusicBandListResponse();
        r.page = q.page;
        r.size = q.size;
        r.totalElements = total;
        r.totalPages = (int) ((total + q.size - 1) / q.size);
        r.items = (long) (q.page - 1) * q.size >= total ? java.util.List.of() : repo.find(q);
        return r;
    }

    @GetMapping("/{id}")
    public MusicBand get(@PathVariable("id") String rawId) {
        int id = BandValidator.parseId(rawId, "id");
        return repo.findById(id).orElseThrow(() -> ApiException.notFound(id));
    }

    @PutMapping("/{id}")
    public MusicBand update(@PathVariable("id") String rawId, @RequestBody(required = false) MusicBandInput input) {
        int id = BandValidator.parseId(rawId, "id");
        BandValidator.validate(input);
        if (!repo.update(id, input)) {
            throw ApiException.notFound(id);
        }
        return repo.findById(id).orElseThrow(() -> ApiException.notFound(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") String rawId) {
        int id = BandValidator.parseId(rawId, "id");
        if (!repo.delete(id)) {
            throw ApiException.notFound(id);
        }
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping("/participants/sum")
    public ParticipantsSumResponse participantsSum() {
        return new ParticipantsSumResponse(repo.sumParticipants());
    }

    @GetMapping("/search/by-name-prefix")
    public MusicBandPrefixSearchResponse searchByPrefix(HttpServletRequest request) {
        String[] values = request.getParameterValues("prefix");
        if (values == null || values.length == 0 || values[0].isEmpty()) {
            throw ApiException.badRequest("Параметр prefix обязателен и не может быть пустым.");
        }
        if (values.length > 1) {
            throw ApiException.badRequest("Параметр prefix указан более одного раза.");
        }
        return new MusicBandPrefixSearchResponse(repo.findByNamePrefix(values[0]));
    }

    @GetMapping("/frontmen/unique")
    public UniqueFrontMenResponse uniqueFrontMen() {
        return new UniqueFrontMenResponse(repo.findUniqueFrontMen());
    }
}
