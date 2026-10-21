(function() {
  const originalFetch = window.fetch;

  function xmlResponse(status, body, extraHeaders = {}) {
    const statusTexts = {
      200: 'OK',
      201: 'Created',
      204: 'No Content',
      400: 'Bad Request',
      404: 'Not Found',
      422: 'Unprocessable Entity',
      500: 'Internal Server Error',
      502: 'Bad Gateway',
      503: 'Service Unavailable',
      504: 'Gateway Timeout'
    };
    const headers = new Headers({
      'Content-Type': 'application/xml; charset=utf-8',
      'X-Mock-Execution': 'success',
      ...extraHeaders
    });
    return new Response(body ? body.trim() + '\n' : null, {
      status,
      statusText: statusTexts[status] || 'OK',
      headers
    });
  }

  function errorXml(code, message) {
    return `<error>\n  <code>${code}</code>\n  <message>${message}</message>\n  <timestamp>${new Date().toISOString()}</timestamp>\n</error>`;
  }

  window.fetch = async function(input, init) {
    const rawUrl = typeof input === 'string' ? input : (input && input.url ? input.url : '');
    let urlObj;
    try {
      urlObj = new URL(rawUrl, window.location.href);
    } catch (e) {
      return originalFetch(input, init);
    }

    const apiIndex = urlObj.pathname.indexOf('/api/v1');
    if (apiIndex === -1) {
      return originalFetch(input, init);
    }

    const apiPath = urlObj.pathname.slice(apiIndex + '/api/v1'.length);
    const method = (init && init.method ? init.method : (typeof input === 'object' && input && input.method ? input.method : 'GET')).toUpperCase();
    const searchParams = urlObj.searchParams;

    // Simulate small realistic network latency (50-80ms)
    await new Promise(resolve => setTimeout(resolve, 60));

    // Support explicit 5xx/error status simulation via query parameter ?status=... or header
    const mockStatus = searchParams.get('status') || (init && init.headers && (init.headers['X-Mock-Status'] || init.headers['x-mock-status']));
    if (mockStatus === '502') {
      return xmlResponse(502, errorXml(502, 'Ошибочный шлюз: получен некорректный ответ от вышестоящего сервиса.'));
    }
    if (mockStatus === '503') {
      return xmlResponse(503, errorXml(503, 'Сервис временно недоступен: исчерпан пул соединений с базой данных. Повторите запрос позже.'));
    }
    if (mockStatus === '504') {
      return xmlResponse(504, errorXml(504, 'Таймаут шлюза: превышено время ожидания ответа от вышестоящего сервиса (Gateway Timeout).'));
    }
    if (mockStatus === '500') {
      return xmlResponse(500, errorXml(500, 'Внутренняя непредвиденная ошибка сервера при обработке запроса.'));
    }

    // 1. GET /bands
    if (apiPath === '/bands' && method === 'GET') {
      return xmlResponse(200, `
<musicBands>
  <page>${searchParams.get('page') || '1'}</page>
  <size>${searchParams.get('size') || '10'}</size>
  <totalPages>1</totalPages>
  <totalElements>2</totalElements>
  <items>
    <musicBand>
      <name>Northern Lights</name>
      <coordinates>
        <x>120</x>
        <y>45.5</y>
      </coordinates>
      <numberOfParticipants>5</numberOfParticipants>
      <genre>SOUL</genre>
      <frontMan>
        <name>Alex Rivers</name>
        <weight>74</weight>
        <location>
          <x>59.9342802</x>
          <y>30</y>
          <name>Санкт-Петербург</name>
        </location>
      </frontMan>
      <id>42</id>
      <creationDate>2026-10-19T11:30:00Z</creationDate>
    </musicBand>
    <musicBand>
      <name>Polar Echo</name>
      <coordinates>
        <x>15</x>
        <y>-12.5</y>
      </coordinates>
      <numberOfParticipants>3</numberOfParticipants>
      <genre>POST_ROCK</genre>
      <frontMan>
        <name>Sam Stone</name>
        <weight>68</weight>
      </frontMan>
      <id>43</id>
      <creationDate>2026-10-19T11:35:00Z</creationDate>
    </musicBand>
  </items>
</musicBands>
      `);
    }

    // 2. POST /bands
    if (apiPath === '/bands' && method === 'POST') {
      let bodyText = init && init.body ? String(init.body) : '';
      let bandName = 'Northern Lights';
      const nameMatch = bodyText.match(/<name>([^<]+)<\/name>/);
      if (nameMatch) {
        bandName = nameMatch[1];
      }
      return xmlResponse(201, `
<musicBand>
  <name>${bandName}</name>
  <coordinates>
    <x>120</x>
    <y>45.5</y>
  </coordinates>
  <numberOfParticipants>5</numberOfParticipants>
  <genre>SOUL</genre>
  <frontMan>
    <name>Alex Rivers</name>
    <weight>74</weight>
    <location>
      <x>59.9342802</x>
      <y>30</y>
      <name>Санкт-Петербург</name>
    </location>
  </frontMan>
  <id>42</id>
  <creationDate>2026-10-19T11:30:00Z</creationDate>
</musicBand>
      `, { 'Location': '/api/v1/bands/42' });
    }

    // 3. GET /bands/participants/sum
    if (apiPath === '/bands/participants/sum' && method === 'GET') {
      return xmlResponse(200, `<participantsSum>125</participantsSum>`);
    }

    // 4. GET /bands/search/by-name-prefix
    if (apiPath === '/bands/search/by-name-prefix' && method === 'GET') {
      const prefix = searchParams.get('prefix');
      if (!prefix || prefix.trim() === '') {
        return xmlResponse(400, errorXml(400, 'Параметр prefix обязателен и не может быть пустым.'));
      }
      return xmlResponse(200, `
<musicBands>
  <musicBand>
    <name>${prefix}ern Lights</name>
    <coordinates>
      <x>120</x>
      <y>45.5</y>
    </coordinates>
    <numberOfParticipants>5</numberOfParticipants>
    <genre>SOUL</genre>
    <frontMan>
      <name>Alex Rivers</name>
      <weight>74</weight>
      <location>
        <x>59.9342802</x>
        <y>30</y>
        <name>Санкт-Петербург</name>
      </location>
    </frontMan>
    <id>42</id>
    <creationDate>2026-10-19T11:30:00Z</creationDate>
  </musicBand>
</musicBands>
      `);
    }

    // 5. GET /bands/frontmen/unique
    if (apiPath === '/bands/frontmen/unique' && method === 'GET') {
      return xmlResponse(200, `
<frontMen>
  <person>
    <name>Alex Rivers</name>
    <weight>74</weight>
    <location>
      <x>59.9342802</x>
      <y>30</y>
      <name>Санкт-Петербург</name>
    </location>
  </person>
  <person>
    <name>Sam Stone</name>
    <weight>68</weight>
  </person>
</frontMen>
      `);
    }

    // 6. /bands/{id}
    const bandIdMatch = apiPath.match(/^\/bands\/([^/]+)$/);
    if (bandIdMatch) {
      const idRaw = bandIdMatch[1];
      const idNum = parseInt(idRaw, 10);

      if (idRaw === '404' || idRaw === '999') {
        return xmlResponse(404, errorXml(404, `Музыкальная группа с id=${idRaw} не найдена.`));
      }
      if (idRaw === '422') {
        return xmlResponse(422, errorXml(422, 'Нарушены ограничения модели данных.'));
      }
      if (idRaw === '500') {
        return xmlResponse(500, errorXml(500, 'Внутренняя непредвиденная ошибка сервера при обработке запроса.'));
      }
      if (idRaw === '502') {
        return xmlResponse(502, errorXml(502, 'Ошибочный шлюз: получен некорректный ответ от вышестоящего сервиса.'));
      }
      if (idRaw === '503') {
        return xmlResponse(503, errorXml(503, 'Сервис временно недоступен: исчерпан пул соединений с базой данных. Повторите запрос позже.'));
      }
      if (idRaw === '504') {
        return xmlResponse(504, errorXml(504, 'Таймаут шлюза: превышено время ожидания ответа от вышестоящего сервиса (Gateway Timeout).'));
      }
      if (!/^\d+$/.test(idRaw) || isNaN(idNum) || idNum <= 0) {
        return xmlResponse(400, errorXml(400, 'Идентификатор группы должен быть целым положительным числом.'));
      }

      if (method === 'GET') {
        return xmlResponse(200, `
<musicBand>
  <name>Northern Lights</name>
  <coordinates>
    <x>120</x>
    <y>45.5</y>
  </coordinates>
  <numberOfParticipants>5</numberOfParticipants>
  <genre>SOUL</genre>
  <frontMan>
    <name>Alex Rivers</name>
    <weight>74</weight>
    <location>
      <x>59.9342802</x>
      <y>30</y>
      <name>Санкт-Петербург</name>
    </location>
  </frontMan>
  <id>${idNum}</id>
  <creationDate>2026-10-19T11:30:00Z</creationDate>
</musicBand>
        `);
      }

      if (method === 'PUT') {
        let bodyText = init && init.body ? String(init.body) : '';
        let bandName = 'Northern Lights';
        const nameMatch = bodyText.match(/<name>([^<]+)<\/name>/);
        if (nameMatch) {
          bandName = nameMatch[1];
        }
        return xmlResponse(200, `
<musicBand>
  <name>${bandName}</name>
  <coordinates>
    <x>120</x>
    <y>45.5</y>
  </coordinates>
  <numberOfParticipants>5</numberOfParticipants>
  <genre>SOUL</genre>
  <frontMan>
    <name>Alex Rivers</name>
    <weight>74</weight>
    <location>
      <x>59.9342802</x>
      <y>30</y>
      <name>Санкт-Петербург</name>
    </location>
  </frontMan>
  <id>${idNum}</id>
  <creationDate>2026-10-19T11:30:00Z</creationDate>
</musicBand>
        `);
      }

      if (method === 'DELETE') {
        return xmlResponse(204, null);
      }
    }

    // 7. POST /grammy/band/{band-id}/participants/remove
    const removeMatch = apiPath.match(/^\/grammy\/band\/([^/]+)\/participants\/remove$/);
    if (removeMatch && method === 'POST') {
      const bandIdRaw = removeMatch[1];
      const bandIdNum = parseInt(bandIdRaw, 10);

      if (bandIdRaw === '404' || bandIdRaw === '999') {
        return xmlResponse(404, errorXml(404, `Музыкальная группа с id=${bandIdRaw} не найдена в MusicBand Service.`));
      }
      if (bandIdRaw === '500') {
        return xmlResponse(500, errorXml(500, 'Внутренняя непредвиденная ошибка сервера при обработке запроса.'));
      }
      if (bandIdRaw === '502') {
        return xmlResponse(502, errorXml(502, 'Ошибочный шлюз: MusicBand Service вернул некорректный ответ.'));
      }
      if (bandIdRaw === '503') {
        return xmlResponse(503, errorXml(503, 'Сервис временно недоступен: Grammy Service перегружен или недоступна база данных.'));
      }
      if (bandIdRaw === '504') {
        return xmlResponse(504, errorXml(504, 'Таймаут шлюза: превышено время ожидания ответа от MusicBand Service (Gateway Timeout).'));
      }
      if (!/^\d+$/.test(bandIdRaw) || isNaN(bandIdNum) || bandIdNum <= 0) {
        return xmlResponse(400, errorXml(400, 'Идентификатор группы band-id должен быть целым положительным числом.'));
      }

      return xmlResponse(200, `
<musicBand>
  <name>Northern Lights</name>
  <coordinates>
    <x>120</x>
    <y>45.5</y>
  </coordinates>
  <numberOfParticipants>4</numberOfParticipants>
  <genre>SOUL</genre>
  <frontMan>
    <name>Alex Rivers</name>
    <weight>74</weight>
    <location>
      <x>59.9342802</x>
      <y>30</y>
      <name>Санкт-Петербург</name>
    </location>
  </frontMan>
  <id>${bandIdNum}</id>
  <creationDate>2026-10-19T11:30:00Z</creationDate>
</musicBand>
      `);
    }

    // 8. POST /grammy/band/{band-id}/reward/{genre}
    const rewardMatch = apiPath.match(/^\/grammy\/band\/([^/]+)\/reward\/([^/]+)$/);
    if (rewardMatch && method === 'POST') {
      const bandIdRaw = rewardMatch[1];
      const genre = decodeURIComponent(rewardMatch[2]);
      const bandIdNum = parseInt(bandIdRaw, 10);
      const validGenres = ['HIP_HOP', 'SOUL', 'POST_ROCK', 'BRIT_POP'];

      if (bandIdRaw === '404' || bandIdRaw === '999') {
        return xmlResponse(404, errorXml(404, `Музыкальная группа с id=${bandIdRaw} не найдена в MusicBand Service.`));
      }
      if (bandIdRaw === '500') {
        return xmlResponse(500, errorXml(500, 'Внутренняя непредвиденная ошибка сервера при обработке запроса.'));
      }
      if (bandIdRaw === '502') {
        return xmlResponse(502, errorXml(502, 'Ошибочный шлюз: MusicBand Service вернул некорректный ответ.'));
      }
      if (bandIdRaw === '503') {
        return xmlResponse(503, errorXml(503, 'Сервис временно недоступен: Grammy Service перегружен или недоступна база данных.'));
      }
      if (bandIdRaw === '504') {
        return xmlResponse(504, errorXml(504, 'Таймаут шлюза: превышено время ожидания ответа от MusicBand Service (Gateway Timeout).'));
      }
      if (!/^\d+$/.test(bandIdRaw) || isNaN(bandIdNum) || bandIdNum <= 0 || !validGenres.includes(genre)) {
        return xmlResponse(400, errorXml(400, `Некорректный band-id (${bandIdRaw}) или недопустимый жанр (${genre}). Допустимые жанры: ${validGenres.join(', ')}.`));
      }

      return xmlResponse(201, `
<grammyAward>
  <id>1</id>
  <bandId>${bandIdNum}</bandId>
  <genre>${genre}</genre>
  <awardedAt>${new Date().toISOString()}</awardedAt>
</grammyAward>
      `);
    }

    // Fallback for unmatched API routes
    return xmlResponse(404, errorXml(404, `Ресурс не найден: ${apiPath}`));
  };
})();

window.onload = function() {
  window.ui = SwaggerUIBundle({
    url: "./openapi.yaml",
    dom_id: '#swagger-ui',
    deepLinking: true,
    presets: [
      SwaggerUIBundle.presets.apis,
      SwaggerUIStandalonePreset
    ],
    plugins: [
      SwaggerUIBundle.plugins.DownloadUrl
    ],
    layout: "StandaloneLayout",
    defaultModelsExpandDepth: 2,
    defaultModelExpandDepth: 2,
    displayRequestDuration: true,
    docExpansion: "list",
    filter: true,
    showExtensions: true,
    showCommonExtensions: true,
    tryItOutEnabled: true,
    validatorUrl: null
  });
};
