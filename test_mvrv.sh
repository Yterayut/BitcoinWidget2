#!/bin/bash
# Test MVRV Z-Score calculation

echo "=== Testing MVRV Z-Score API ==="
echo ""

echo "1️⃣ Fetching latest data from Coin Metrics..."
curl -s "https://community-api.coinmetrics.io/v4/timeseries/asset-metrics?assets=btc&metrics=CapMrktCurUSD,CapRealUSD&limit_per_asset=1" | python3 -m json.tool

echo ""
echo "2️⃣ Calculating MVRV Z-Score..."
python3 << 'EOF'
import json
import urllib.request

# Fetch latest data
url = "https://community-api.coinmetrics.io/v4/timeseries/asset-metrics?assets=btc&metrics=CapMrktCurUSD,CapRealUSD&limit_per_asset=1"
with urllib.request.urlopen(url) as response:
    data = json.load(response)

if 'data' in data and len(data['data']) > 0:
    latest = data['data'][0]
    market_cap = float(latest['CapMrktCurUSD'])
    realized_cap = float(latest['CapRealUSD'])
    date = latest['time']

    current_mvrv = market_cap / realized_cap

    # Use historical averages (based on Bitcoin's history)
    historical_mean = 1.6
    historical_std_dev = 0.6

    z_score = (current_mvrv - historical_mean) / historical_std_dev

    print(f"\n📊 MVRV Z-Score Analysis ({date[:10]}):")
    print(f"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    print(f"Market Cap:     ${market_cap:,.0f}")
    print(f"Realized Cap:   ${realized_cap:,.0f}")
    print(f"Current MVRV:   {current_mvrv:.4f}")
    print(f"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    print(f"Historical Mean: {historical_mean}")
    print(f"Historical Std:  {historical_std_dev}")
    print(f"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    print(f"🎯 MVRV Z-Score: {z_score:.2f}")
    print(f"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")

    if z_score > 7:
        status = "🔴 Extremely Overvalued (Bubble)"
    elif z_score > 4:
        status = "🟠 Overvalued (Consider selling)"
    elif z_score > 2:
        status = "🟡 Fair Value / Slightly Overvalued"
    elif z_score > -0.5:
        status = "🟢 Fair Value"
    else:
        status = "🔵 Undervalued (Opportunity)"

    print(f"Status: {status}\n")
else:
    print("❌ No data available")
EOF
