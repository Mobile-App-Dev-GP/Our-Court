#!/usr/bin/env python3
import json
import os
import time
import urllib.request
import urllib.parse
import math
import ssl

OVERPASS_ENDPOINTS = [
    "https://overpass-api.de/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
    "https://z.overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter"
]

OVERPASS_QUERY = """[out:json][timeout:90];
area["ISO3166-2"="US-DC"]->.dc;
(
  nwr["leisure"="pitch"]["sport"~"tennis"](area.dc);
  nwr["leisure"~"park|recreation_ground"]["name"](area.dc);
  nwr["amenity"="community_centre"]["name"](area.dc);
);
out tags center;"""

NOMINATIM_USER_AGENT = "OurCourt-test/1.0 (contact@ourcourt.app)"

def haversine_distance_meters(lat1, lon1, lat2, lon2):
    R = 6371000.0  # Earth radius in meters
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)
    a = math.sin(delta_phi / 2.0)**2 + math.cos(phi1) * math.cos(phi2) * math.sin(delta_lambda / 2.0)**2
    c = 2.0 * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))
    return R * c

def fetch_overpass_data():
    print("Fetching Washington, DC tennis courts and parks from Overpass API...")
    data = urllib.parse.urlencode({'data': OVERPASS_QUERY}).encode('utf-8')
    ctx = ssl._create_unverified_context()

    for endpoint in OVERPASS_ENDPOINTS:
        try:
            print(f"Connecting to {endpoint}...")
            req = urllib.request.Request(endpoint, data=data, headers={'User-Agent': NOMINATIM_USER_AGENT})
            with urllib.request.urlopen(req, context=ctx, timeout=60) as response:
                result = json.loads(response.read().decode('utf-8'))
                elements = result.get('elements', [])
                if elements:
                    return elements
        except Exception as e:
            print(f"Endpoint {endpoint} failed: {e}")
            time.sleep(2)

    raise RuntimeError("All Overpass endpoints failed or returned empty response.")

def reverse_geocode_nominatim(lat, lon):
    url = f"https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat={lat}&lon={lon}"
    req = urllib.request.Request(url, headers={'User-Agent': NOMINATIM_USER_AGENT})
    ctx = ssl._create_unverified_context()
    try:
        with urllib.request.urlopen(req, context=ctx, timeout=10) as response:
            data = json.loads(response.read().decode('utf-8'))
            address = data.get('address', {})
            road = address.get('road') or address.get('pedestrian') or address.get('footway')
            display_name = data.get('display_name')
            return road, display_name
    except Exception as e:
        print(f"Nominatim lookup failed for ({lat}, {lon}): {e}")
        return None, None

def process_elements(elements):
    raw_courts = []
    parks = []

    for elem in elements:
        osm_type = elem.get('type')
        osm_id = elem.get('id')
        tags = elem.get('tags', {})

        if 'center' in elem:
            lat = elem['center']['lat']
            lon = elem['center']['lon']
        elif 'lat' in elem and 'lon' in elem:
            lat = elem['lat']
            lon = elem['lon']
        else:
            continue

        is_pitch = tags.get('leisure') == 'pitch' and 'tennis' in tags.get('sport', '')
        if is_pitch:
            raw_courts.append({
                'osmId': f"{osm_type}/{osm_id}",
                'lat': lat,
                'lon': lon,
                'name': tags.get('name'),
                'operator': tags.get('operator'),
                'surface': tags.get('surface'),
                'lit': tags.get('lit'),
                'access': tags.get('access'),
                'fee': tags.get('fee'),
                'opening_hours': tags.get('opening_hours'),
                'addr_street': tags.get('addr:street'),
                'addr_housenumber': tags.get('addr:housenumber')
            })
        elif tags.get('name'):
            parks.append({
                'name': tags.get('name'),
                'lat': lat,
                'lon': lon
            })

    # Group nearby tennis courts (~50 meters)
    clusters = []
    for court in raw_courts:
        matched_cluster = None
        court_explicit_name = court['name']

        if court_explicit_name:
            for cluster in clusters:
                if cluster['explicit_name'] and cluster['explicit_name'].lower() == court_explicit_name.lower():
                    matched_cluster = cluster
                    break

        if not matched_cluster:
            for cluster in clusters:
                dist = haversine_distance_meters(court['lat'], court['lon'], cluster['lat'], cluster['lon'])
                if dist <= 50.0:
                    matched_cluster = cluster
                    break

        if matched_cluster:
            matched_cluster['courts'].append(court)
        else:
            clusters.append({
                'explicit_name': court_explicit_name,
                'lat': court['lat'],
                'lon': court['lon'],
                'courts': [court]
            })

    print(f"Grouped {len(raw_courts)} courts into {len(clusters)} locations. Reverse geocoding via Nominatim...")

    formatted_locations = []
    for idx, cluster in enumerate(clusters):
        court_count = len(cluster['courts'])
        primary_court = cluster['courts'][0]
        osm_ids = [c['osmId'] for c in cluster['courts']]

        # Real OSM properties without inventing values
        surfaces = list(set(c['surface'] for c in cluster['courts'] if c['surface']))
        lit_values = list(set(c['lit'] for c in cluster['courts'] if c['lit']))
        access_values = list(set(c['access'] for c in cluster['courts'] if c['access']))
        fee_values = list(set(c['fee'] for c in cluster['courts'] if c['fee']))
        hours_values = list(set(c['opening_hours'] for c in cluster['courts'] if c['opening_hours']))

        # Nominatim Reverse Geocoding (1 request per second strict compliance)
        road_name, display_address = reverse_geocode_nominatim(cluster['lat'], cluster['lon'])
        time.sleep(1.2)  # Strict Nominatim policy compliance

        # Priority 1: The court's own OSM name
        court_name = cluster['explicit_name']

        # Priority 2: Containing park/rec center name (within 50m)
        if not court_name:
            nearby_50m_parks = [p for p in parks if haversine_distance_meters(cluster['lat'], cluster['lon'], p['lat'], p['lon']) <= 50.0]
            if nearby_50m_parks:
                pname = nearby_50m_parks[0]['name']
                court_name = pname if "tennis" in pname.lower() or "court" in pname.lower() else f"{pname} Tennis Courts"

        # Priority 3: Nearest named park within ~150 meters
        if not court_name:
            nearby_150m_parks = []
            for p in parks:
                dist = haversine_distance_meters(cluster['lat'], cluster['lon'], p['lat'], p['lon'])
                if dist <= 150.0:
                    nearby_150m_parks.append((dist, p['name']))
            if nearby_150m_parks:
                nearby_150m_parks.sort(key=lambda x: x[0])
                pname = nearby_150m_parks[0][1]
                court_name = pname if "tennis" in pname.lower() or "court" in pname.lower() else f"{pname} Tennis Courts"

        # Priority 4: "Tennis courts on [street]" using the street from Nominatim address lookup
        if not court_name:
            street = primary_court['addr_street'] or road_name
            if street:
                court_name = f"Tennis courts on {street}"
            else:
                court_name = "Unnamed tennis courts"

        formatted_locations.append({
            'courtId': f"dc_court_{idx + 1}",
            'osmIds': osm_ids,
            'name': court_name,
            'formattedAddress': display_address,
            'latitude': cluster['lat'],
            'longitude': cluster['lon'],
            'courtCount': court_count,
            'surface': surfaces[0] if surfaces else None,
            'hasLighting': (lit_values[0] in ['yes', '24/7']) if lit_values else None,
            'accessFee': fee_values[0] if fee_values else (access_values[0] if access_values else None),
            'openingHours': hours_values[0] if hours_values else None
        })

    return formatted_locations

if __name__ == '__main__':
    elements = fetch_overpass_data()
    print(f"Retrieved {len(elements)} elements from Overpass.")
    locations = process_elements(elements)
    print(f"Processed {len(locations)} court locations.")

    output_dir = 'app/src/main/assets'
    os.makedirs(output_dir, exist_ok=True)
    output_path = os.path.join(output_dir, 'dc_tennis_courts.json')
    with open(output_path, 'w', encoding='utf-8') as f:
        json.dump(locations, f, indent=2)
    print(f"Successfully saved {len(locations)} court locations to {output_path}")
