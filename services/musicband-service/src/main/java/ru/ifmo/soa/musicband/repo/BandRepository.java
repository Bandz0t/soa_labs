package ru.ifmo.soa.musicband.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.ifmo.soa.musicband.model.Coordinates;
import ru.ifmo.soa.musicband.model.Location;
import ru.ifmo.soa.musicband.model.MusicBand;
import ru.ifmo.soa.musicband.model.MusicBandInput;
import ru.ifmo.soa.musicband.model.MusicGenre;
import ru.ifmo.soa.musicband.model.Person;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class BandRepository {
    private static final String TABLE = "soa_lab2_music_band";
    private static final String COLUMNS = "id, name, coord_x, coord_y, creation_date, number_of_participants, genre, "
            + "front_man_name, front_man_weight, location_x, location_y, location_name";

    private static final RowMapper<MusicBand> BAND_MAPPER = (rs, n) -> {
        MusicBand b = new MusicBand();
        b.id = rs.getInt("id");
        b.name = rs.getString("name");
        b.coordinates = new Coordinates();
        b.coordinates.x = rs.getLong("coord_x");
        b.coordinates.y = rs.getFloat("coord_y");
        b.creationDate = rs.getObject("creation_date", OffsetDateTime.class).withOffsetSameInstant(ZoneOffset.UTC);
        b.numberOfParticipants = getLong(rs, "number_of_participants");
        String genre = rs.getString("genre");
        b.genre = genre == null ? null : MusicGenre.valueOf(genre);
        b.frontMan = mapPerson(rs);
        return b;
    };

    private final JdbcTemplate jdbc;

    public BandRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public MusicBand create(MusicBandInput in) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE + " (name, coord_x, coord_y, creation_date, "
                    + "number_of_participants, genre, front_man_name, front_man_weight, location_x, location_y, location_name) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", new String[]{"id"});
            ps.setObject(4, now);
            bindEditable(ps, in, new int[]{1, 2, 3, 5, 6, 7, 8, 9, 10, 11});
            return ps;
        }, keys);
        int id = keys.getKey().intValue();
        return findById(id).orElseThrow();
    }

    public Optional<MusicBand> findById(int id) {
        List<MusicBand> list = jdbc.query("SELECT " + COLUMNS + " FROM " + TABLE + " WHERE id = ?", BAND_MAPPER, id);
        return list.stream().findFirst();
    }

    public boolean update(int id, MusicBandInput in) {
        int updated = jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET name = ?, coord_x = ?, coord_y = ?, "
                    + "number_of_participants = ?, genre = ?, front_man_name = ?, front_man_weight = ?, "
                    + "location_x = ?, location_y = ?, location_name = ? WHERE id = ?");
            bindEditable(ps, in, new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10});
            ps.setInt(11, id);
            return ps;
        });
        return updated > 0;
    }

    public boolean delete(int id) {
        return jdbc.update("DELETE FROM " + TABLE + " WHERE id = ?", id) > 0;
    }

    public long count(BandQuery q) {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM " + TABLE + q.whereClause(), Long.class, q.whereArgs());
        return total == null ? 0 : total;
    }

    public List<MusicBand> find(BandQuery q) {
        List<Object> args = new ArrayList<>(List.of(q.whereArgs()));
        args.add(q.size);
        args.add((long) (q.page - 1) * q.size);
        return jdbc.query("SELECT " + COLUMNS + " FROM " + TABLE + q.whereClause() + q.orderByClause()
                + " LIMIT ? OFFSET ?", BAND_MAPPER, args.toArray());
    }

    /** Сумма numberOfParticipants (null = 0); выход за int64 - ArithmeticException (500). */
    public long sumParticipants() {
        BigDecimal sum = jdbc.queryForObject("SELECT COALESCE(SUM(number_of_participants), 0) FROM " + TABLE, BigDecimal.class);
        return sum == null ? 0 : sum.longValueExact();
    }

    /** Регистрозависимый префиксный поиск без интерпретации спецсимволов LIKE. */
    public List<MusicBand> findByNamePrefix(String prefix) {
        return jdbc.query("SELECT " + COLUMNS + " FROM " + TABLE + " WHERE starts_with(name, ?) ORDER BY id",
                BAND_MAPPER, prefix);
    }

    /** Уникальные фронтмены: равенство по name, weight и всем полям location (null = null). */
    public List<Person> findUniqueFrontMen() {
        return jdbc.query("SELECT DISTINCT front_man_name, front_man_weight, location_x, location_y, location_name FROM "
                        + TABLE + " WHERE front_man_name IS NOT NULL ORDER BY front_man_name, front_man_weight",
                (rs, n) -> mapPerson(rs));
    }

    private static void bindEditable(PreparedStatement ps, MusicBandInput in, int[] idx) throws SQLException {
        ps.setString(idx[0], in.name);
        ps.setLong(idx[1], in.coordinates.x);
        ps.setFloat(idx[2], in.coordinates.y);
        setNullable(ps, idx[3], in.numberOfParticipants, Types.BIGINT);
        setNullable(ps, idx[4], in.genre == null ? null : in.genre.name(), Types.VARCHAR);
        Person p = in.frontMan;
        Location l = p == null ? null : p.location;
        setNullable(ps, idx[5], p == null ? null : p.name, Types.VARCHAR);
        setNullable(ps, idx[6], p == null ? null : p.weight, Types.BIGINT);
        setNullable(ps, idx[7], l == null ? null : l.x, Types.DOUBLE);
        setNullable(ps, idx[8], l == null ? null : l.y, Types.BIGINT);
        setNullable(ps, idx[9], l == null ? null : l.name, Types.VARCHAR);
    }

    private static void setNullable(PreparedStatement ps, int i, Object v, int sqlType) throws SQLException {
        if (v == null) {
            ps.setNull(i, sqlType);
        } else {
            ps.setObject(i, v, sqlType);
        }
    }

    private static Person mapPerson(ResultSet rs) throws SQLException {
        String name = rs.getString("front_man_name");
        if (name == null) {
            return null;
        }
        Person p = new Person();
        p.name = name;
        p.weight = getLong(rs, "front_man_weight");
        double lx = rs.getDouble("location_x");
        if (!rs.wasNull()) {
            Location l = new Location();
            l.x = lx;
            l.y = getLong(rs, "location_y");
            l.name = rs.getString("location_name");
            p.location = l;
        }
        return p;
    }

    private static Long getLong(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }
}
