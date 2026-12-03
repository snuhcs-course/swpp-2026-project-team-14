# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
"""Weather and place lookups against a stand-in for the network."""
import io
import json
from urllib.error import URLError

import pytest

from recommendation import places, weather


def serve(monkeypatch, module, *replies):
    calls, replies = [], list(replies)

    def opener(request, timeout):
        calls.append(getattr(request, "full_url", request))
        reply = replies.pop(0)
        if isinstance(reply, Exception):
            raise reply
        return io.BytesIO(json.dumps(reply).encode())

    monkeypatch.setattr(module, "urlopen", opener)
    return calls


def day(code=3, chance=10):
    return {"daily": {"time": ["2026-12-05"], "weather_code": [code], "precipitation_probability_max": [chance],
                      "temperature_2m_min": [1], "temperature_2m_max": [9],
                      "apparent_temperature_min": [-2], "apparent_temperature_max": [6]}}


def test_current_weather_is_read_for_the_chosen_place(monkeypatch):
    calls = serve(monkeypatch, weather, {"current": {"temperature_2m": 3, "apparent_temperature": 0, "weather_code": 71}})
    now = weather.current(35.1, 129.0)
    assert (now.temp, now.apparent, now.snow, now.rain, now.label) == (3, 0, True, False, "눈")
    assert "latitude=35.1" in calls[0] and "longitude=129.0" in calls[0]


@pytest.mark.parametrize("reply", [URLError("down"), TimeoutError(), {"current": {}}, {}])
def test_unreadable_weather_is_one_kind_of_error(monkeypatch, reply):
    serve(monkeypatch, weather, reply)
    with pytest.raises(weather.WeatherError):
        weather.current()


def test_a_days_forecast_is_asked_for_once(monkeypatch):
    monkeypatch.setattr(weather, "_DAILY_CACHE", {})
    calls = serve(monkeypatch, weather, day(chance=80), {"daily": {"weather_code": []}})
    first = weather.daily(35.18, 129.07, "2026-12-05")
    assert weather.daily(35.18, 129.07, "2026-12-05") is first and len(calls) == 1
    assert (first.apparent, first.spread, first.rain) == (2.0, 8, True)
    with pytest.raises(weather.WeatherError):
        weather.daily(35.18, 129.07, "2026-12-06")


def test_the_forecast_cache_does_not_grow_without_limit(monkeypatch):
    monkeypatch.setattr(weather, "_DAILY_CACHE", {("old", i): (0.0, None) for i in range(257)})
    serve(monkeypatch, weather, day())
    weather.daily(37.5, 127.0, "2026-12-05")
    assert len(weather._DAILY_CACHE) == 1


def test_wet_days_avoid_fabrics_hems_and_colours_that_suffer():
    rainy = weather.parse({"current": {"temperature_2m": 15, "weather_code": 61}})
    assert weather.rain_penalty(rainy, "상의", {"소재": ["스웨이드"]})[0] < weather.rain_penalty(rainy, "하의", {"기장": "맥시"})[0] < 0
    assert weather.rain_penalty(rainy, "하의", {"색상": "화이트"})[0] < 0
    assert weather.rain_penalty(rainy, "상의", {"색상": "화이트"}) == (0.0, None)
    assert weather.rain_penalty(weather.manual(15), "상의", {"소재": ["스웨이드"]}) == (0.0, None)


def test_place_searches_are_spaced_out_and_name_the_app(monkeypatch):
    waits, clock = [], [100.0]
    monkeypatch.setattr(places, "_last_call", 99.5)
    monkeypatch.setattr(places.time, "monotonic", lambda: clock[0])
    monkeypatch.setattr(places.time, "sleep", waits.append)
    requests = []
    monkeypatch.setattr(places, "urlopen", lambda request, timeout: requests.append(request) or io.BytesIO(b'[{"name": "x"}]'))
    assert places._fetch("홍대", 6) == [{"name": "x"}]
    assert waits == [pytest.approx(places.MIN_INTERVAL - 0.5)]
    assert requests[0].get_header("User-agent") == places.USER_AGENT and "countrycodes=kr" in requests[0].full_url


def test_a_failed_or_odd_place_reply_is_handled(monkeypatch):
    monkeypatch.setattr(places.time, "sleep", lambda _: None)
    serve(monkeypatch, places, {"error": "busy"}, URLError("down"))
    assert places._fetch("홍대", 6) == []
    with pytest.raises(places.PlaceError):
        places._fetch("홍대", 6)
    assert places.search("   ") == []
