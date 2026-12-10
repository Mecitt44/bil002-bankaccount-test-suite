/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 98.22364589400117, "KoPercent": 1.7763541059988353};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9822364589400117, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [0.9119718309859155, 500, 1500, "2 - POST transfer C -> B 1 TL"], "isController": false}, {"data": [1.0, 500, 1500, "SETUP - Hesap B ac (STANDARD, 1000)"], "isController": false}, {"data": [1.0, 500, 1500, "KONTROL - Hesap B bakiyesi"], "isController": false}, {"data": [1.0, 500, 1500, "1 - POST deposit 10 TL (ayni hesap)"], "isController": false}, {"data": [1.0, 500, 1500, "SETUP - Hesap A ac (PREMIUM, 0) - yatirma hedefi"], "isController": false}, {"data": [0.0, 500, 1500, "KONTROL - B + C toplami korunmali"], "isController": false}, {"data": [1.0, 500, 1500, "1 - GET bakiye sorgula"], "isController": false}, {"data": [1.0, 500, 1500, "KONTROL - Hesap A bakiyesi"], "isController": false}, {"data": [0.0, 500, 1500, "KONTROL - Hesap A islem gecmisi ile tutarlilik"], "isController": false}, {"data": [1.0, 500, 1500, "SETUP - Hesap C ac (STANDARD, 1000)"], "isController": false}, {"data": [0.8788927335640139, 500, 1500, "2 - POST transfer B -> C 1 TL"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 6868, 122, 1.7763541059988353, 1.371432731508447, 0, 59, 1.0, 2.0, 3.0, 4.0, 75.75306354301094, 32.69186308430672, 13.028050134840012], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["2 - POST transfer C -> B 1 TL", 568, 50, 8.80281690140845, 1.5176056338028174, 0, 9, 1.0, 2.0, 3.0, 5.0, 19.653979238754324, 5.286379487456748, 4.433661332179931], "isController": false}, {"data": ["SETUP - Hesap B ac (STANDARD, 1000)", 1, 0, 0.0, 3.0, 3, 3, 3.0, 3.0, 3.0, 3.0, 333.3333333333333, 127.27864583333333, 76.171875], "isController": false}, {"data": ["KONTROL - Hesap B bakiyesi", 1, 0, 0.0, 1.0, 1, 1, 1.0, 1.0, 1.0, 1.0, 1000.0, 375.0, 140.625], "isController": false}, {"data": ["1 - POST deposit 10 TL (ayni hesap)", 2870, 0, 0.0, 1.5010452961672471, 0, 59, 1.0, 2.0, 3.0, 4.0, 48.23367281772041, 18.05693637398743, 8.761194476656247], "isController": false}, {"data": ["SETUP - Hesap A ac (PREMIUM, 0) - yatirma hedefi", 1, 0, 0.0, 22.0, 22, 22, 22.0, 22.0, 22.0, 22.0, 45.45454545454545, 17.045454545454547, 10.076349431818182], "isController": false}, {"data": ["KONTROL - B + C toplami korunmali", 1, 1, 100.0, 2.0, 2, 2, 2.0, 2.0, 2.0, 2.0, 500.0, 187.98828125, 70.3125], "isController": false}, {"data": ["1 - GET bakiye sorgula", 2845, 0, 0.0, 1.1391915641476296, 0, 54, 1.0, 2.0, 2.0, 3.0, 48.22115629078459, 17.887270202672926, 6.781100103391583], "isController": false}, {"data": ["KONTROL - Hesap A bakiyesi", 1, 0, 0.0, 1.0, 1, 1, 1.0, 1.0, 1.0, 1.0, 1000.0, 372.0703125, 140.625], "isController": false}, {"data": ["KONTROL - Hesap A islem gecmisi ile tutarlilik", 1, 1, 100.0, 52.0, 52, 52, 52.0, 52.0, 52.0, 52.0, 19.230769230769234, 10057.035006009615, 2.9484675480769234], "isController": false}, {"data": ["SETUP - Hesap C ac (STANDARD, 1000)", 1, 0, 0.0, 2.0, 2, 2, 2.0, 2.0, 2.0, 2.0, 500.0, 190.91796875, 114.2578125], "isController": false}, {"data": ["2 - POST transfer B -> C 1 TL", 578, 70, 12.110726643598616, 1.6003460207612448, 0, 9, 1.0, 3.0, 3.0, 4.210000000000036, 19.657189498027478, 5.311644461637872, 4.434385521527683], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["500", 120, 98.36065573770492, 1.7472335468841003], "isController": false}, {"data": ["KAYIP GUNCELLEME: Basarili DEPOSIT kaydi=2870, beklenen bakiye=28700.0, gercek bakiye=19280.0, fark=9420.0", 1, 0.819672131147541, 0.014560279557367502], "isController": false}, {"data": ["TOPLAM KORUNMADI: B=973.0, C=1018.0, toplam=1991.0 (beklenen 2000)", 1, 0.819672131147541, 0.014560279557367502], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 6868, 122, "500", 120, "KAYIP GUNCELLEME: Basarili DEPOSIT kaydi=2870, beklenen bakiye=28700.0, gercek bakiye=19280.0, fark=9420.0", 1, "TOPLAM KORUNMADI: B=973.0, C=1018.0, toplam=1991.0 (beklenen 2000)", 1, "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": ["2 - POST transfer C -> B 1 TL", 568, 50, "500", 50, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["KONTROL - B + C toplami korunmali", 1, 1, "TOPLAM KORUNMADI: B=973.0, C=1018.0, toplam=1991.0 (beklenen 2000)", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["KONTROL - Hesap A islem gecmisi ile tutarlilik", 1, 1, "KAYIP GUNCELLEME: Basarili DEPOSIT kaydi=2870, beklenen bakiye=28700.0, gercek bakiye=19280.0, fark=9420.0", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": ["2 - POST transfer B -> C 1 TL", 578, 70, "500", 70, "", "", "", "", "", "", "", ""], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
