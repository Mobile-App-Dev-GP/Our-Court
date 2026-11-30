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
USER_AGENT = "OurCourt-DC-CourtFetcher/1.0 (https://github.com/Mobile-App-Dev-GP/Our-Court)"

OVERPASS_QUERY = """[out:json][timeout:60];
area["ISO3166-2"="US-DC"]->.dc;
nwr["leisure"="pitch"]["sport"~"tennis"](area.dc);
out tags center;"""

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
    print("Fetching Washington, DC tennis courts from Overpass API...")
    data = urllib.parse.urlencode({'data': OVERPASS_QUERY}).encode('utf-8')
    ctx = ssl._create_unverified_context()

    for endpoint in OVERPASS_ENDPOINTS:
        try:
            print(f"Connecting to {endpoint}...")
            req = urllib.request.Request(endpoint, data=data, headers={'User-Agent': USER_AGENT})
            with urllib.request.urlopen(req, context=ctx, timeout=60) as response:
                result = json.loads(response.read().decode('utf-8'))
                elements = result.get('elements', [])
                if elements:
                    return elements
        except Exception as e:
            print(f"Endpoint {endpoint} failed: {e}")
            time.sleep(2)

    raise RuntimeError("All Overpass endpoints failed or returned empty response.")

def process_elements(elements):
    raw_courts = []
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

    # Group courts by location name or proximity (~50m)
    clusters = []
    for court in raw_courts:
        matched_cluster = None
        court_name = court['name'] or court['operator']

        # Try matching by explicit name
        if court_name:
            for cluster in clusters:
                if cluster['park_name'] and cluster['park_name'].lower() == court_name.lower():
                    matched_cluster = cluster
                    break

        # Try matching by distance (~50 meters)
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
                'park_name': court_name,
                'lat': court['lat'],
                'lon': court['lon'],
                'courts': [court]
            })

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

        # Address & naming
        street = primary_court['addr_street']
        location_name = cluster['park_name']
        if not location_name:
            if street:
                location_name = f"Tennis courts near {street}"
            else:
                location_name = f"Tennis courts ({primary_court['lat']:.4f}, {primary_court['lon']:.4f})"

        address_parts = []
        if primary_court['addr_housenumber']:
            address_parts.append(primary_court['addr_housenumber'])
        if street:
            address_parts.append(street)
        address_parts.append("Washington, DC")
        formatted_address = ", ".join(address_parts) if street else "Washington, DC"

        formatted_locations.append({
            'courtId': f"dc_court_{idx + 1}",
            'osmIds': osm_ids,
            'name': location_name,
            'formattedAddress': formatted_address,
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
    print(f"Retrieved {len(elements)} raw elements from Overpass.")
    locations = process_elements(elements)
    print(f"Grouped into {len(locations)} court locations.")

    output_dir = 'app/src/main/assets'
    os.makedirs(output_dir, exist_ok=True)
    output_path = os.path.join(output_dir, 'dc_tennis_courts.json')
    with open(output_path, 'w', encoding='utf-8') as f:
        json.dump(locations, f, indent=2)
    print(f"Successfully saved {len(locations)} court locations to {output_path}")
