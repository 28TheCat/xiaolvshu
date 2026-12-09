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
$(document).ready(function() {

    $(".click-title").mouseenter( function(    e){
        e.preventDefault();
        this.style.cursor="pointer";
    });
    $(".click-title").mousedown( function(event){
        event.preventDefault();
    });

    // Ugly code while this script is shared among several pages
    try{
        refreshHitsPerSecond(true);
    } catch(e){}
    try{
        refreshResponseTimeOverTime(true);
    } catch(e){}
    try{
        refreshResponseTimePercentiles();
    } catch(e){}
});


var responseTimePercentilesInfos = {
        data: {"result": {"minY": 9.0, "minX": 0.0, "maxY": 7815.0, "series": [{"data": [[0.0, 9.0], [0.1, 11.0], [0.2, 12.0], [0.3, 13.0], [0.4, 13.0], [0.5, 14.0], [0.6, 14.0], [0.7, 14.0], [0.8, 15.0], [0.9, 15.0], [1.0, 15.0], [1.1, 16.0], [1.2, 16.0], [1.3, 16.0], [1.4, 16.0], [1.5, 16.0], [1.6, 17.0], [1.7, 17.0], [1.8, 17.0], [1.9, 17.0], [2.0, 17.0], [2.1, 17.0], [2.2, 18.0], [2.3, 18.0], [2.4, 18.0], [2.5, 18.0], [2.6, 18.0], [2.7, 18.0], [2.8, 19.0], [2.9, 19.0], [3.0, 19.0], [3.1, 19.0], [3.2, 19.0], [3.3, 19.0], [3.4, 19.0], [3.5, 20.0], [3.6, 20.0], [3.7, 20.0], [3.8, 20.0], [3.9, 20.0], [4.0, 20.0], [4.1, 20.0], [4.2, 21.0], [4.3, 21.0], [4.4, 21.0], [4.5, 21.0], [4.6, 21.0], [4.7, 21.0], [4.8, 21.0], [4.9, 21.0], [5.0, 22.0], [5.1, 22.0], [5.2, 22.0], [5.3, 22.0], [5.4, 22.0], [5.5, 22.0], [5.6, 23.0], [5.7, 23.0], [5.8, 23.0], [5.9, 23.0], [6.0, 23.0], [6.1, 23.0], [6.2, 23.0], [6.3, 23.0], [6.4, 23.0], [6.5, 24.0], [6.6, 24.0], [6.7, 24.0], [6.8, 24.0], [6.9, 24.0], [7.0, 24.0], [7.1, 24.0], [7.2, 24.0], [7.3, 24.0], [7.4, 25.0], [7.5, 25.0], [7.6, 25.0], [7.7, 25.0], [7.8, 25.0], [7.9, 25.0], [8.0, 25.0], [8.1, 25.0], [8.2, 26.0], [8.3, 26.0], [8.4, 26.0], [8.5, 26.0], [8.6, 26.0], [8.7, 26.0], [8.8, 26.0], [8.9, 26.0], [9.0, 27.0], [9.1, 27.0], [9.2, 27.0], [9.3, 27.0], [9.4, 27.0], [9.5, 27.0], [9.6, 27.0], [9.7, 27.0], [9.8, 28.0], [9.9, 28.0], [10.0, 28.0], [10.1, 28.0], [10.2, 28.0], [10.3, 28.0], [10.4, 28.0], [10.5, 28.0], [10.6, 28.0], [10.7, 28.0], [10.8, 29.0], [10.9, 29.0], [11.0, 29.0], [11.1, 29.0], [11.2, 29.0], [11.3, 29.0], [11.4, 29.0], [11.5, 29.0], [11.6, 30.0], [11.7, 30.0], [11.8, 30.0], [11.9, 30.0], [12.0, 30.0], [12.1, 30.0], [12.2, 30.0], [12.3, 30.0], [12.4, 30.0], [12.5, 31.0], [12.6, 31.0], [12.7, 31.0], [12.8, 31.0], [12.9, 31.0], [13.0, 31.0], [13.1, 31.0], [13.2, 31.0], [13.3, 32.0], [13.4, 32.0], [13.5, 32.0], [13.6, 32.0], [13.7, 32.0], [13.8, 32.0], [13.9, 32.0], [14.0, 32.0], [14.1, 33.0], [14.2, 33.0], [14.3, 33.0], [14.4, 33.0], [14.5, 33.0], [14.6, 33.0], [14.7, 33.0], [14.8, 34.0], [14.9, 34.0], [15.0, 34.0], [15.1, 34.0], [15.2, 34.0], [15.3, 34.0], [15.4, 34.0], [15.5, 35.0], [15.6, 35.0], [15.7, 35.0], [15.8, 35.0], [15.9, 35.0], [16.0, 35.0], [16.1, 35.0], [16.2, 36.0], [16.3, 36.0], [16.4, 36.0], [16.5, 36.0], [16.6, 36.0], [16.7, 36.0], [16.8, 36.0], [16.9, 37.0], [17.0, 37.0], [17.1, 37.0], [17.2, 37.0], [17.3, 37.0], [17.4, 37.0], [17.5, 38.0], [17.6, 38.0], [17.7, 38.0], [17.8, 38.0], [17.9, 38.0], [18.0, 38.0], [18.1, 38.0], [18.2, 39.0], [18.3, 39.0], [18.4, 39.0], [18.5, 39.0], [18.6, 39.0], [18.7, 39.0], [18.8, 40.0], [18.9, 40.0], [19.0, 40.0], [19.1, 40.0], [19.2, 40.0], [19.3, 40.0], [19.4, 41.0], [19.5, 41.0], [19.6, 41.0], [19.7, 41.0], [19.8, 41.0], [19.9, 41.0], [20.0, 42.0], [20.1, 42.0], [20.2, 42.0], [20.3, 42.0], [20.4, 42.0], [20.5, 42.0], [20.6, 43.0], [20.7, 43.0], [20.8, 43.0], [20.9, 43.0], [21.0, 43.0], [21.1, 44.0], [21.2, 44.0], [21.3, 44.0], [21.4, 44.0], [21.5, 44.0], [21.6, 45.0], [21.7, 45.0], [21.8, 45.0], [21.9, 45.0], [22.0, 45.0], [22.1, 45.0], [22.2, 46.0], [22.3, 46.0], [22.4, 46.0], [22.5, 46.0], [22.6, 46.0], [22.7, 47.0], [22.8, 47.0], [22.9, 47.0], [23.0, 47.0], [23.1, 47.0], [23.2, 48.0], [23.3, 48.0], [23.4, 48.0], [23.5, 48.0], [23.6, 48.0], [23.7, 49.0], [23.8, 49.0], [23.9, 49.0], [24.0, 49.0], [24.1, 50.0], [24.2, 50.0], [24.3, 50.0], [24.4, 50.0], [24.5, 51.0], [24.6, 51.0], [24.7, 51.0], [24.8, 51.0], [24.9, 51.0], [25.0, 52.0], [25.1, 52.0], [25.2, 52.0], [25.3, 52.0], [25.4, 53.0], [25.5, 53.0], [25.6, 53.0], [25.7, 53.0], [25.8, 54.0], [25.9, 54.0], [26.0, 54.0], [26.1, 54.0], [26.2, 55.0], [26.3, 55.0], [26.4, 55.0], [26.5, 55.0], [26.6, 56.0], [26.7, 56.0], [26.8, 56.0], [26.9, 56.0], [27.0, 57.0], [27.1, 57.0], [27.2, 57.0], [27.3, 57.0], [27.4, 58.0], [27.5, 58.0], [27.6, 58.0], [27.7, 58.0], [27.8, 59.0], [27.9, 59.0], [28.0, 59.0], [28.1, 60.0], [28.2, 60.0], [28.3, 60.0], [28.4, 61.0], [28.5, 61.0], [28.6, 61.0], [28.7, 61.0], [28.8, 61.0], [28.9, 62.0], [29.0, 62.0], [29.1, 62.0], [29.2, 63.0], [29.3, 63.0], [29.4, 63.0], [29.5, 63.0], [29.6, 64.0], [29.7, 64.0], [29.8, 64.0], [29.9, 65.0], [30.0, 65.0], [30.1, 65.0], [30.2, 65.0], [30.3, 66.0], [30.4, 66.0], [30.5, 66.0], [30.6, 67.0], [30.7, 67.0], [30.8, 67.0], [30.9, 67.0], [31.0, 68.0], [31.1, 68.0], [31.2, 68.0], [31.3, 69.0], [31.4, 69.0], [31.5, 69.0], [31.6, 69.0], [31.7, 70.0], [31.8, 70.0], [31.9, 70.0], [32.0, 70.0], [32.1, 71.0], [32.2, 71.0], [32.3, 71.0], [32.4, 71.0], [32.5, 72.0], [32.6, 72.0], [32.7, 72.0], [32.8, 73.0], [32.9, 73.0], [33.0, 73.0], [33.1, 74.0], [33.2, 74.0], [33.3, 74.0], [33.4, 74.0], [33.5, 75.0], [33.6, 75.0], [33.7, 75.0], [33.8, 76.0], [33.9, 76.0], [34.0, 76.0], [34.1, 77.0], [34.2, 77.0], [34.3, 77.0], [34.4, 77.0], [34.5, 78.0], [34.6, 78.0], [34.7, 78.0], [34.8, 79.0], [34.9, 79.0], [35.0, 79.0], [35.1, 80.0], [35.2, 80.0], [35.3, 80.0], [35.4, 81.0], [35.5, 81.0], [35.6, 81.0], [35.7, 82.0], [35.8, 82.0], [35.9, 82.0], [36.0, 83.0], [36.1, 83.0], [36.2, 83.0], [36.3, 84.0], [36.4, 84.0], [36.5, 84.0], [36.6, 85.0], [36.7, 85.0], [36.8, 85.0], [36.9, 86.0], [37.0, 86.0], [37.1, 86.0], [37.2, 87.0], [37.3, 87.0], [37.4, 88.0], [37.5, 88.0], [37.6, 88.0], [37.7, 89.0], [37.8, 89.0], [37.9, 89.0], [38.0, 90.0], [38.1, 90.0], [38.2, 90.0], [38.3, 91.0], [38.4, 91.0], [38.5, 91.0], [38.6, 92.0], [38.7, 92.0], [38.8, 92.0], [38.9, 93.0], [39.0, 93.0], [39.1, 93.0], [39.2, 94.0], [39.3, 94.0], [39.4, 94.0], [39.5, 95.0], [39.6, 95.0], [39.7, 95.0], [39.8, 96.0], [39.9, 96.0], [40.0, 96.0], [40.1, 97.0], [40.2, 97.0], [40.3, 97.0], [40.4, 98.0], [40.5, 98.0], [40.6, 98.0], [40.7, 98.0], [40.8, 99.0], [40.9, 99.0], [41.0, 99.0], [41.1, 100.0], [41.2, 100.0], [41.3, 101.0], [41.4, 101.0], [41.5, 101.0], [41.6, 102.0], [41.7, 102.0], [41.8, 102.0], [41.9, 103.0], [42.0, 103.0], [42.1, 103.0], [42.2, 104.0], [42.3, 104.0], [42.4, 104.0], [42.5, 105.0], [42.6, 105.0], [42.7, 105.0], [42.8, 106.0], [42.9, 106.0], [43.0, 106.0], [43.1, 107.0], [43.2, 107.0], [43.3, 107.0], [43.4, 108.0], [43.5, 108.0], [43.6, 108.0], [43.7, 109.0], [43.8, 109.0], [43.9, 110.0], [44.0, 110.0], [44.1, 110.0], [44.2, 111.0], [44.3, 111.0], [44.4, 111.0], [44.5, 112.0], [44.6, 112.0], [44.7, 113.0], [44.8, 113.0], [44.9, 113.0], [45.0, 114.0], [45.1, 114.0], [45.2, 115.0], [45.3, 115.0], [45.4, 115.0], [45.5, 116.0], [45.6, 116.0], [45.7, 116.0], [45.8, 117.0], [45.9, 117.0], [46.0, 118.0], [46.1, 118.0], [46.2, 118.0], [46.3, 119.0], [46.4, 119.0], [46.5, 120.0], [46.6, 120.0], [46.7, 120.0], [46.8, 121.0], [46.9, 121.0], [47.0, 121.0], [47.1, 122.0], [47.2, 122.0], [47.3, 123.0], [47.4, 123.0], [47.5, 124.0], [47.6, 124.0], [47.7, 124.0], [47.8, 125.0], [47.9, 125.0], [48.0, 126.0], [48.1, 126.0], [48.2, 127.0], [48.3, 127.0], [48.4, 127.0], [48.5, 128.0], [48.6, 128.0], [48.7, 129.0], [48.8, 129.0], [48.9, 129.0], [49.0, 130.0], [49.1, 130.0], [49.2, 131.0], [49.3, 131.0], [49.4, 132.0], [49.5, 132.0], [49.6, 132.0], [49.7, 133.0], [49.8, 133.0], [49.9, 133.0], [50.0, 134.0], [50.1, 134.0], [50.2, 135.0], [50.3, 135.0], [50.4, 135.0], [50.5, 136.0], [50.6, 136.0], [50.7, 137.0], [50.8, 137.0], [50.9, 138.0], [51.0, 138.0], [51.1, 138.0], [51.2, 139.0], [51.3, 139.0], [51.4, 140.0], [51.5, 140.0], [51.6, 140.0], [51.7, 141.0], [51.8, 141.0], [51.9, 142.0], [52.0, 142.0], [52.1, 142.0], [52.2, 143.0], [52.3, 143.0], [52.4, 144.0], [52.5, 144.0], [52.6, 145.0], [52.7, 145.0], [52.8, 145.0], [52.9, 146.0], [53.0, 146.0], [53.1, 147.0], [53.2, 147.0], [53.3, 148.0], [53.4, 148.0], [53.5, 148.0], [53.6, 149.0], [53.7, 149.0], [53.8, 150.0], [53.9, 150.0], [54.0, 151.0], [54.1, 151.0], [54.2, 152.0], [54.3, 152.0], [54.4, 153.0], [54.5, 153.0], [54.6, 154.0], [54.7, 154.0], [54.8, 155.0], [54.9, 155.0], [55.0, 155.0], [55.1, 156.0], [55.2, 156.0], [55.3, 157.0], [55.4, 157.0], [55.5, 158.0], [55.6, 158.0], [55.7, 159.0], [55.8, 159.0], [55.9, 160.0], [56.0, 160.0], [56.1, 161.0], [56.2, 161.0], [56.3, 162.0], [56.4, 162.0], [56.5, 163.0], [56.6, 163.0], [56.7, 164.0], [56.8, 164.0], [56.9, 165.0], [57.0, 165.0], [57.1, 165.0], [57.2, 166.0], [57.3, 167.0], [57.4, 167.0], [57.5, 168.0], [57.6, 168.0], [57.7, 168.0], [57.8, 169.0], [57.9, 169.0], [58.0, 170.0], [58.1, 170.0], [58.2, 171.0], [58.3, 171.0], [58.4, 172.0], [58.5, 172.0], [58.6, 173.0], [58.7, 173.0], [58.8, 174.0], [58.9, 174.0], [59.0, 175.0], [59.1, 175.0], [59.2, 176.0], [59.3, 176.0], [59.4, 177.0], [59.5, 178.0], [59.6, 178.0], [59.7, 179.0], [59.8, 179.0], [59.9, 180.0], [60.0, 180.0], [60.1, 181.0], [60.2, 181.0], [60.3, 182.0], [60.4, 182.0], [60.5, 183.0], [60.6, 184.0], [60.7, 184.0], [60.8, 185.0], [60.9, 185.0], [61.0, 186.0], [61.1, 186.0], [61.2, 187.0], [61.3, 187.0], [61.4, 188.0], [61.5, 188.0], [61.6, 189.0], [61.7, 190.0], [61.8, 190.0], [61.9, 191.0], [62.0, 191.0], [62.1, 192.0], [62.2, 192.0], [62.3, 193.0], [62.4, 194.0], [62.5, 194.0], [62.6, 195.0], [62.7, 195.0], [62.8, 196.0], [62.9, 197.0], [63.0, 197.0], [63.1, 198.0], [63.2, 198.0], [63.3, 199.0], [63.4, 200.0], [63.5, 200.0], [63.6, 201.0], [63.7, 202.0], [63.8, 202.0], [63.9, 203.0], [64.0, 203.0], [64.1, 204.0], [64.2, 205.0], [64.3, 205.0], [64.4, 206.0], [64.5, 207.0], [64.6, 208.0], [64.7, 208.0], [64.8, 209.0], [64.9, 210.0], [65.0, 210.0], [65.1, 211.0], [65.2, 211.0], [65.3, 212.0], [65.4, 213.0], [65.5, 213.0], [65.6, 214.0], [65.7, 215.0], [65.8, 215.0], [65.9, 216.0], [66.0, 217.0], [66.1, 217.0], [66.2, 218.0], [66.3, 219.0], [66.4, 219.0], [66.5, 220.0], [66.6, 221.0], [66.7, 221.0], [66.8, 222.0], [66.9, 222.0], [67.0, 223.0], [67.1, 224.0], [67.2, 225.0], [67.3, 225.0], [67.4, 226.0], [67.5, 227.0], [67.6, 227.0], [67.7, 228.0], [67.8, 229.0], [67.9, 229.0], [68.0, 230.0], [68.1, 231.0], [68.2, 231.0], [68.3, 232.0], [68.4, 232.0], [68.5, 233.0], [68.6, 234.0], [68.7, 235.0], [68.8, 235.0], [68.9, 236.0], [69.0, 237.0], [69.1, 237.0], [69.2, 238.0], [69.3, 239.0], [69.4, 240.0], [69.5, 240.0], [69.6, 241.0], [69.7, 241.0], [69.8, 242.0], [69.9, 243.0], [70.0, 244.0], [70.1, 244.0], [70.2, 245.0], [70.3, 246.0], [70.4, 247.0], [70.5, 248.0], [70.6, 248.0], [70.7, 249.0], [70.8, 250.0], [70.9, 251.0], [71.0, 251.0], [71.1, 252.0], [71.2, 252.0], [71.3, 253.0], [71.4, 254.0], [71.5, 255.0], [71.6, 255.0], [71.7, 256.0], [71.8, 257.0], [71.9, 257.0], [72.0, 258.0], [72.1, 259.0], [72.2, 260.0], [72.3, 261.0], [72.4, 261.0], [72.5, 262.0], [72.6, 263.0], [72.7, 263.0], [72.8, 264.0], [72.9, 265.0], [73.0, 265.0], [73.1, 266.0], [73.2, 267.0], [73.3, 268.0], [73.4, 268.0], [73.5, 269.0], [73.6, 270.0], [73.7, 271.0], [73.8, 272.0], [73.9, 272.0], [74.0, 273.0], [74.1, 274.0], [74.2, 275.0], [74.3, 276.0], [74.4, 277.0], [74.5, 277.0], [74.6, 278.0], [74.7, 279.0], [74.8, 280.0], [74.9, 281.0], [75.0, 282.0], [75.1, 282.0], [75.2, 283.0], [75.3, 284.0], [75.4, 285.0], [75.5, 286.0], [75.6, 287.0], [75.7, 288.0], [75.8, 289.0], [75.9, 290.0], [76.0, 291.0], [76.1, 291.0], [76.2, 292.0], [76.3, 293.0], [76.4, 294.0], [76.5, 295.0], [76.6, 296.0], [76.7, 297.0], [76.8, 298.0], [76.9, 299.0], [77.0, 300.0], [77.1, 301.0], [77.2, 301.0], [77.3, 302.0], [77.4, 304.0], [77.5, 304.0], [77.6, 305.0], [77.7, 306.0], [77.8, 307.0], [77.9, 308.0], [78.0, 309.0], [78.1, 310.0], [78.2, 311.0], [78.3, 311.0], [78.4, 312.0], [78.5, 313.0], [78.6, 314.0], [78.7, 315.0], [78.8, 317.0], [78.9, 318.0], [79.0, 319.0], [79.1, 320.0], [79.2, 321.0], [79.3, 322.0], [79.4, 323.0], [79.5, 324.0], [79.6, 325.0], [79.7, 326.0], [79.8, 327.0], [79.9, 328.0], [80.0, 329.0], [80.1, 331.0], [80.2, 332.0], [80.3, 333.0], [80.4, 334.0], [80.5, 335.0], [80.6, 336.0], [80.7, 338.0], [80.8, 338.0], [80.9, 340.0], [81.0, 341.0], [81.1, 342.0], [81.2, 343.0], [81.3, 344.0], [81.4, 346.0], [81.5, 347.0], [81.6, 348.0], [81.7, 350.0], [81.8, 351.0], [81.9, 352.0], [82.0, 353.0], [82.1, 355.0], [82.2, 356.0], [82.3, 357.0], [82.4, 359.0], [82.5, 360.0], [82.6, 361.0], [82.7, 363.0], [82.8, 364.0], [82.9, 365.0], [83.0, 366.0], [83.1, 368.0], [83.2, 369.0], [83.3, 371.0], [83.4, 372.0], [83.5, 373.0], [83.6, 375.0], [83.7, 376.0], [83.8, 377.0], [83.9, 379.0], [84.0, 381.0], [84.1, 382.0], [84.2, 384.0], [84.3, 386.0], [84.4, 387.0], [84.5, 389.0], [84.6, 390.0], [84.7, 392.0], [84.8, 393.0], [84.9, 395.0], [85.0, 396.0], [85.1, 397.0], [85.2, 398.0], [85.3, 400.0], [85.4, 401.0], [85.5, 403.0], [85.6, 405.0], [85.7, 407.0], [85.8, 408.0], [85.9, 410.0], [86.0, 411.0], [86.1, 413.0], [86.2, 414.0], [86.3, 416.0], [86.4, 418.0], [86.5, 419.0], [86.6, 421.0], [86.7, 422.0], [86.8, 424.0], [86.9, 426.0], [87.0, 428.0], [87.1, 429.0], [87.2, 431.0], [87.3, 433.0], [87.4, 435.0], [87.5, 437.0], [87.6, 438.0], [87.7, 440.0], [87.8, 442.0], [87.9, 444.0], [88.0, 445.0], [88.1, 447.0], [88.2, 449.0], [88.3, 451.0], [88.4, 453.0], [88.5, 455.0], [88.6, 457.0], [88.7, 460.0], [88.8, 462.0], [88.9, 465.0], [89.0, 467.0], [89.1, 469.0], [89.2, 471.0], [89.3, 474.0], [89.4, 476.0], [89.5, 478.0], [89.6, 481.0], [89.7, 483.0], [89.8, 485.0], [89.9, 488.0], [90.0, 490.0], [90.1, 493.0], [90.2, 495.0], [90.3, 497.0], [90.4, 499.0], [90.5, 501.0], [90.6, 504.0], [90.7, 507.0], [90.8, 509.0], [90.9, 512.0], [91.0, 515.0], [91.1, 517.0], [91.2, 520.0], [91.3, 523.0], [91.4, 526.0], [91.5, 528.0], [91.6, 531.0], [91.7, 533.0], [91.8, 536.0], [91.9, 539.0], [92.0, 542.0], [92.1, 545.0], [92.2, 549.0], [92.3, 552.0], [92.4, 556.0], [92.5, 559.0], [92.6, 563.0], [92.7, 566.0], [92.8, 569.0], [92.9, 573.0], [93.0, 576.0], [93.1, 580.0], [93.2, 585.0], [93.3, 588.0], [93.4, 591.0], [93.5, 595.0], [93.6, 599.0], [93.7, 603.0], [93.8, 607.0], [93.9, 612.0], [94.0, 616.0], [94.1, 621.0], [94.2, 626.0], [94.3, 629.0], [94.4, 633.0], [94.5, 637.0], [94.6, 641.0], [94.7, 645.0], [94.8, 650.0], [94.9, 655.0], [95.0, 660.0], [95.1, 666.0], [95.2, 672.0], [95.3, 677.0], [95.4, 684.0], [95.5, 690.0], [95.6, 696.0], [95.7, 701.0], [95.8, 707.0], [95.9, 713.0], [96.0, 719.0], [96.1, 725.0], [96.2, 732.0], [96.3, 739.0], [96.4, 746.0], [96.5, 754.0], [96.6, 762.0], [96.7, 769.0], [96.8, 776.0], [96.9, 784.0], [97.0, 791.0], [97.1, 801.0], [97.2, 811.0], [97.3, 819.0], [97.4, 828.0], [97.5, 837.0], [97.6, 848.0], [97.7, 857.0], [97.8, 866.0], [97.9, 878.0], [98.0, 890.0], [98.1, 909.0], [98.2, 924.0], [98.3, 941.0], [98.4, 958.0], [98.5, 982.0], [98.6, 1005.0], [98.7, 1027.0], [98.8, 1055.0], [98.9, 1080.0], [99.0, 1107.0], [99.1, 1146.0], [99.2, 1183.0], [99.3, 1224.0], [99.4, 1269.0], [99.5, 1341.0], [99.6, 1431.0], [99.7, 1560.0], [99.8, 1734.0], [99.9, 2101.0]], "isOverall": false, "label": "POST /user/findById", "isController": false}], "supportsControllersDiscrimination": true, "maxX": 100.0, "title": "Response Time Percentiles"}},
        getOptions: function() {
            return {
                series: {
                    points: { show: false }
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendResponseTimePercentiles'
                },
                xaxis: {
                    tickDecimals: 1,
                    axisLabel: "Percentiles",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Percentile value in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s : %x.2 percentile was %y ms"
                },
                selection: { mode: "xy" },
            };
        },
        createGraph: function() {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesResponseTimePercentiles"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotResponseTimesPercentiles"), dataset, options);
            // setup overview
            $.plot($("#overviewResponseTimesPercentiles"), dataset, prepareOverviewOptions(options));
        }
};

/**
 * @param elementId Id of element where we display message
 */
function setEmptyGraph(elementId) {
    $(function() {
        $(elementId).text("No graph series with filter="+seriesFilter);
    });
}

// Response times percentiles
function refreshResponseTimePercentiles() {
    var infos = responseTimePercentilesInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyResponseTimePercentiles");
        return;
    }
    if (isGraph($("#flotResponseTimesPercentiles"))){
        infos.createGraph();
    } else {
        var choiceContainer = $("#choicesResponseTimePercentiles");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotResponseTimesPercentiles", "#overviewResponseTimesPercentiles");
        $('#bodyResponseTimePercentiles .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
}

var responseTimeDistributionInfos = {
        data: {"result": {"minY": 1.0, "minX": 0.0, "maxY": 24603.0, "series": [{"data": [[0.0, 24603.0], [600.0, 1242.0], [700.0, 843.0], [800.0, 585.0], [900.0, 312.0], [1000.0, 234.0], [1100.0, 168.0], [1200.0, 114.0], [1300.0, 84.0], [1400.0, 49.0], [1500.0, 49.0], [1600.0, 24.0], [100.0, 13433.0], [1700.0, 29.0], [1800.0, 21.0], [1900.0, 15.0], [2000.0, 7.0], [2100.0, 11.0], [2200.0, 7.0], [2300.0, 7.0], [2400.0, 7.0], [2500.0, 2.0], [2600.0, 4.0], [2700.0, 3.0], [2800.0, 1.0], [2900.0, 1.0], [3100.0, 2.0], [200.0, 8143.0], [3400.0, 1.0], [3600.0, 2.0], [3700.0, 1.0], [4400.0, 1.0], [4500.0, 1.0], [4600.0, 1.0], [300.0, 4997.0], [4700.0, 1.0], [5100.0, 1.0], [5600.0, 1.0], [5700.0, 1.0], [400.0, 3069.0], [6600.0, 1.0], [6500.0, 1.0], [7400.0, 1.0], [7500.0, 1.0], [7800.0, 1.0], [500.0, 1918.0]], "isOverall": false, "label": "POST /user/findById", "isController": false}], "supportsControllersDiscrimination": true, "granularity": 100, "maxX": 7800.0, "title": "Response Time Distribution"}},
        getOptions: function() {
            var granularity = this.data.result.granularity;
            return {
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendResponseTimeDistribution'
                },
                xaxis:{
                    axisLabel: "Response times in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Number of responses",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                bars : {
                    show: true,
                    barWidth: this.data.result.granularity
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: function(label, xval, yval, flotItem){
                        return yval + " responses for " + label + " were between " + xval + " and " + (xval + granularity) + " ms";
                    }
                }
            };
        },
        createGraph: function() {
            var data = this.data;
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotResponseTimeDistribution"), prepareData(data.result.series, $("#choicesResponseTimeDistribution")), options);
        }

};

// Response time distribution
function refreshResponseTimeDistribution() {
    var infos = responseTimeDistributionInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyResponseTimeDistribution");
        return;
    }
    if (isGraph($("#flotResponseTimeDistribution"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesResponseTimeDistribution");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        $('#footerResponseTimeDistribution .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};


var syntheticResponseTimeDistributionInfos = {
        data: {"result": {"minY": 206.0, "minX": 0.0, "ticks": [[0, "Requests having \nresponse time <= 500ms"], [1, "Requests having \nresponse time > 500ms and <= 1,500ms"], [2, "Requests having \nresponse time > 1,500ms"], [3, "Requests in error"]], "maxY": 54271.0, "series": [{"data": [[0.0, 54271.0]], "color": "#9ACD32", "isOverall": false, "label": "Requests having \nresponse time <= 500ms", "isController": false}, {"data": [[1.0, 5523.0]], "color": "yellow", "isOverall": false, "label": "Requests having \nresponse time > 500ms and <= 1,500ms", "isController": false}, {"data": [[2.0, 206.0]], "color": "orange", "isOverall": false, "label": "Requests having \nresponse time > 1,500ms", "isController": false}, {"data": [], "color": "#FF6347", "isOverall": false, "label": "Requests in error", "isController": false}], "supportsControllersDiscrimination": false, "maxX": 2.0, "title": "Synthetic Response Times Distribution"}},
        getOptions: function() {
            return {
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendSyntheticResponseTimeDistribution'
                },
                xaxis:{
                    axisLabel: "Response times ranges",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                    tickLength:0,
                    min:-0.5,
                    max:3.5
                },
                yaxis: {
                    axisLabel: "Number of responses",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                bars : {
                    show: true,
                    align: "center",
                    barWidth: 0.25,
                    fill:.75
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: function(label, xval, yval, flotItem){
                        return yval + " " + label;
                    }
                }
            };
        },
        createGraph: function() {
            var data = this.data;
            var options = this.getOptions();
            prepareOptions(options, data);
            options.xaxis.ticks = data.result.ticks;
            $.plot($("#flotSyntheticResponseTimeDistribution"), prepareData(data.result.series, $("#choicesSyntheticResponseTimeDistribution")), options);
        }

};

// Response time distribution
function refreshSyntheticResponseTimeDistribution() {
    var infos = syntheticResponseTimeDistributionInfos;
    prepareSeries(infos.data, true);
    if (isGraph($("#flotSyntheticResponseTimeDistribution"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesSyntheticResponseTimeDistribution");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        $('#footerSyntheticResponseTimeDistribution .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var activeThreadsOverTimeInfos = {
        data: {"result": {"minY": 182.9811075975016, "minX": 1.79647158E12, "maxY": 199.9639723778814, "series": [{"data": [[1.79647164E12, 182.9811075975016], [1.79647158E12, 199.9639723778814]], "isOverall": false, "label": "200 users x 300 lookups", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 60000, "maxX": 1.79647164E12, "title": "Active Threads Over Time"}},
        getOptions: function() {
            return {
                series: {
                    stack: true,
                    lines: {
                        show: true,
                        fill: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Number of active threads",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20
                },
                legend: {
                    noColumns: 6,
                    show: true,
                    container: '#legendActiveThreadsOverTime'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                selection: {
                    mode: 'xy'
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s : At %x there were %y active threads"
                }
            };
        },
        createGraph: function() {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesActiveThreadsOverTime"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotActiveThreadsOverTime"), dataset, options);
            // setup overview
            $.plot($("#overviewActiveThreadsOverTime"), dataset, prepareOverviewOptions(options));
        }
};

// Active Threads Over Time
function refreshActiveThreadsOverTime(fixTimestamps) {
    var infos = activeThreadsOverTimeInfos;
    prepareSeries(infos.data);
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotActiveThreadsOverTime"))) {
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesActiveThreadsOverTime");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotActiveThreadsOverTime", "#overviewActiveThreadsOverTime");
        $('#footerActiveThreadsOverTime .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var timeVsThreadsInfos = {
        data: {"result": {"minY": 11.333333333333334, "minX": 1.0, "maxY": 336.9, "series": [{"data": [[2.0, 12.0], [3.0, 11.333333333333334], [4.0, 17.5], [5.0, 12.5], [6.0, 13.125000000000002], [7.0, 13.0], [8.0, 14.61538461538462], [9.0, 12.0], [10.0, 22.61904761904762], [11.0, 17.5], [12.0, 18.0], [13.0, 20.599999999999998], [15.0, 35.0], [16.0, 36.5], [17.0, 23.045454545454547], [18.0, 21.52941176470588], [19.0, 22.91304347826087], [21.0, 26.357142857142858], [22.0, 23.285714285714285], [23.0, 31.0], [24.0, 23.875], [25.0, 35.0], [26.0, 24.909090909090907], [27.0, 22.22222222222222], [28.0, 21.5], [29.0, 21.661290322580644], [30.0, 25.0], [31.0, 23.166666666666668], [33.0, 28.83333333333333], [32.0, 32.666666666666664], [35.0, 30.666666666666664], [34.0, 31.666666666666668], [37.0, 51.0], [36.0, 31.25], [39.0, 32.69387755102041], [38.0, 35.666666666666664], [41.0, 46.38461538461539], [40.0, 39.083333333333336], [43.0, 57.153846153846146], [42.0, 52.18750000000001], [45.0, 104.14285714285714], [44.0, 92.66666666666666], [46.0, 102.0], [49.0, 39.666666666666664], [48.0, 68.58333333333333], [51.0, 52.333333333333336], [50.0, 50.9], [53.0, 38.297297297297284], [52.0, 49.38235294117648], [55.0, 34.55555555555556], [54.0, 47.04109589041095], [57.0, 36.5], [56.0, 39.1875], [59.0, 38.78571428571429], [58.0, 45.61538461538461], [60.0, 66.47058823529412], [63.0, 52.0], [62.0, 75.2439024390244], [67.0, 64.72727272727273], [66.0, 37.8], [65.0, 74.39130434782611], [64.0, 43.0], [71.0, 41.375], [70.0, 65.64], [69.0, 68.2], [68.0, 42.81818181818183], [75.0, 59.933333333333344], [74.0, 48.25], [73.0, 68.16666666666667], [78.0, 62.09090909090909], [77.0, 53.74285714285714], [76.0, 60.83870967741937], [83.0, 34.0], [82.0, 51.25000000000001], [81.0, 45.285714285714285], [80.0, 69.0], [87.0, 93.22727272727272], [86.0, 119.33333333333333], [85.0, 72.35937499999997], [84.0, 57.66666666666667], [91.0, 65.33333333333334], [90.0, 93.98507462686568], [89.0, 92.75], [88.0, 111.31250000000001], [95.0, 58.525], [94.0, 77.08695652173911], [93.0, 91.0], [92.0, 81.3157894736842], [99.0, 78.0], [98.0, 60.75], [97.0, 39.5], [96.0, 67.99999999999999], [103.0, 122.0], [102.0, 39.5], [101.0, 97.75], [100.0, 82.1111111111111], [104.0, 114.86538461538466], [107.0, 145.1153846153846], [106.0, 108.2083333333333], [105.0, 184.53571428571433], [111.0, 205.12121212121215], [110.0, 203.15384615384616], [109.0, 150.70967741935482], [108.0, 169.45945945945945], [113.0, 91.0], [114.0, 127.4146341463415], [115.0, 67.22727272727272], [112.0, 107.125], [119.0, 64.57142857142856], [118.0, 100.22222222222221], [116.0, 107.93333333333334], [123.0, 112.64285714285714], [122.0, 74.66666666666667], [121.0, 111.59016393442623], [120.0, 111.41666666666667], [125.0, 95.2190476190476], [126.0, 99.55555555555556], [127.0, 156.75], [124.0, 88.17391304347824], [128.0, 177.45454545454547], [133.0, 159.9857142857143], [134.0, 185.2592592592593], [135.0, 94.20000000000002], [132.0, 68.87499999999999], [131.0, 100.7], [130.0, 203.82352941176467], [129.0, 159.81283422459893], [138.0, 119.39999999999998], [143.0, 144.41176470588232], [142.0, 105.75], [141.0, 106.87421383647802], [140.0, 193.03448275862067], [139.0, 120.0], [137.0, 68.58823529411764], [136.0, 84.11111111111111], [151.0, 83.12280701754386], [150.0, 62.33333333333333], [149.0, 115.86842105263156], [148.0, 74.11111111111111], [147.0, 47.12499999999999], [146.0, 67.45], [145.0, 157.52307692307696], [144.0, 158.48936170212767], [159.0, 226.59259259259264], [158.0, 176.36363636363637], [157.0, 106.7934782608695], [156.0, 107.01818181818182], [155.0, 141.76470588235293], [154.0, 88.5], [153.0, 117.05084745762713], [152.0, 132.1111111111111], [167.0, 78.6], [166.0, 194.7], [165.0, 209.48611111111106], [164.0, 178.43333333333334], [163.0, 138.42857142857142], [162.0, 101.68965517241378], [161.0, 111.28000000000002], [160.0, 164.81553398058244], [175.0, 199.9466666666667], [174.0, 313.9662921348314], [173.0, 328.0816326530613], [172.0, 189.26136363636365], [171.0, 121.81481481481485], [170.0, 190.80701754385962], [169.0, 144.45000000000002], [168.0, 154.05000000000004], [178.0, 336.9], [181.0, 185.7], [183.0, 129.41025641025644], [182.0, 165.01666666666668], [180.0, 87.00000000000001], [179.0, 149.06666666666666], [177.0, 122.63333333333333], [176.0, 134.69230769230765], [185.0, 176.26666666666665], [187.0, 315.4499999999999], [191.0, 203.0526315789474], [190.0, 127.4074074074074], [189.0, 162.4102564102564], [188.0, 166.00487804878048], [186.0, 199.925], [184.0, 168.48275862068968], [198.0, 225.2820512820513], [199.0, 225.92298531163146], [197.0, 197.31750162654498], [196.0, 119.17204301075273], [195.0, 145.12068965517244], [194.0, 36.00000000000001], [193.0, 148.68840579710158], [192.0, 164.7866666666667], [200.0, 222.2766565961743], [1.0, 12.3]], "isOverall": false, "label": "POST /user/findById", "isController": false}, {"data": [[192.98230000000243, 211.67531666666858]], "isOverall": false, "label": "POST /user/findById-Aggregated", "isController": false}], "supportsControllersDiscrimination": true, "maxX": 200.0, "title": "Time VS Threads"}},
        getOptions: function() {
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    axisLabel: "Number of active threads",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Average response times in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20
                },
                legend: { noColumns: 2,show: true, container: '#legendTimeVsThreads' },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s: At %x.2 active threads, Average response time was %y.2 ms"
                }
            };
        },
        createGraph: function() {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesTimeVsThreads"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotTimesVsThreads"), dataset, options);
            // setup overview
            $.plot($("#overviewTimesVsThreads"), dataset, prepareOverviewOptions(options));
        }
};

// Time vs threads
function refreshTimeVsThreads(){
    var infos = timeVsThreadsInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyTimeVsThreads");
        return;
    }
    if(isGraph($("#flotTimesVsThreads"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesTimeVsThreads");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotTimesVsThreads", "#overviewTimesVsThreads");
        $('#footerTimeVsThreads .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var bytesThroughputOverTimeInfos = {
        data : {"result": {"minY": 102775.0, "minX": 1.79647158E12, "maxY": 173034.61666666667, "series": [{"data": [[1.79647164E12, 120675.38333333333], [1.79647158E12, 173034.61666666667]], "isOverall": false, "label": "Bytes received per second", "isController": false}, {"data": [[1.79647164E12, 102775.0], [1.79647158E12, 147225.0]], "isOverall": false, "label": "Bytes sent per second", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 60000, "maxX": 1.79647164E12, "title": "Bytes Throughput Over Time"}},
        getOptions : function(){
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity) ,
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Bytes / sec",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendBytesThroughputOverTime'
                },
                selection: {
                    mode: "xy"
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s at %x was %y"
                }
            };
        },
        createGraph : function() {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesBytesThroughputOverTime"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotBytesThroughputOverTime"), dataset, options);
            // setup overview
            $.plot($("#overviewBytesThroughputOverTime"), dataset, prepareOverviewOptions(options));
        }
};

// Bytes throughput Over Time
function refreshBytesThroughputOverTime(fixTimestamps) {
    var infos = bytesThroughputOverTimeInfos;
    prepareSeries(infos.data);
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotBytesThroughputOverTime"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesBytesThroughputOverTime");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotBytesThroughputOverTime", "#overviewBytesThroughputOverTime");
        $('#footerBytesThroughputOverTime .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
}

var responseTimesOverTimeInfos = {
        data: {"result": {"minY": 185.2528987269935, "minX": 1.79647158E12, "maxY": 230.12030905077313, "series": [{"data": [[1.79647164E12, 185.2528987269935], [1.79647158E12, 230.12030905077313]], "isOverall": false, "label": "POST /user/findById", "isController": false}], "supportsControllersDiscrimination": true, "granularity": 60000, "maxX": 1.79647164E12, "title": "Response Time Over Time"}},
        getOptions: function(){
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Average response time in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendResponseTimesOverTime'
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s : at %x Average response time was %y ms"
                }
            };
        },
        createGraph: function() {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesResponseTimesOverTime"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotResponseTimesOverTime"), dataset, options);
            // setup overview
            $.plot($("#overviewResponseTimesOverTime"), dataset, prepareOverviewOptions(options));
        }
};

// Response Times Over Time
function refreshResponseTimeOverTime(fixTimestamps) {
    var infos = responseTimesOverTimeInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyResponseTimeOverTime");
        return;
    }
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotResponseTimesOverTime"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesResponseTimesOverTime");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotResponseTimesOverTime", "#overviewResponseTimesOverTime");
        $('#footerResponseTimesOverTime .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var latenciesOverTimeInfos = {
        data: {"result": {"minY": 185.18681585988736, "minX": 1.79647158E12, "maxY": 230.05314994056693, "series": [{"data": [[1.79647164E12, 185.18681585988736], [1.79647158E12, 230.05314994056693]], "isOverall": false, "label": "POST /user/findById", "isController": false}], "supportsControllersDiscrimination": true, "granularity": 60000, "maxX": 1.79647164E12, "title": "Latencies Over Time"}},
        getOptions: function() {
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Average response latencies in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendLatenciesOverTime'
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s : at %x Average latency was %y ms"
                }
            };
        },
        createGraph: function () {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesLatenciesOverTime"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotLatenciesOverTime"), dataset, options);
            // setup overview
            $.plot($("#overviewLatenciesOverTime"), dataset, prepareOverviewOptions(options));
        }
};

// Latencies Over Time
function refreshLatenciesOverTime(fixTimestamps) {
    var infos = latenciesOverTimeInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyLatenciesOverTime");
        return;
    }
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotLatenciesOverTime"))) {
        infos.createGraph();
    }else {
        var choiceContainer = $("#choicesLatenciesOverTime");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotLatenciesOverTime", "#overviewLatenciesOverTime");
        $('#footerLatenciesOverTime .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var connectTimeOverTimeInfos = {
        data: {"result": {"minY": 0.012162490878131888, "minX": 1.79647158E12, "maxY": 0.11886568177958719, "series": [{"data": [[1.79647164E12, 0.012162490878131888], [1.79647158E12, 0.11886568177958719]], "isOverall": false, "label": "POST /user/findById", "isController": false}], "supportsControllersDiscrimination": true, "granularity": 60000, "maxX": 1.79647164E12, "title": "Connect Time Over Time"}},
        getOptions: function() {
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getConnectTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Average Connect Time in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendConnectTimeOverTime'
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s : at %x Average connect time was %y ms"
                }
            };
        },
        createGraph: function () {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesConnectTimeOverTime"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotConnectTimeOverTime"), dataset, options);
            // setup overview
            $.plot($("#overviewConnectTimeOverTime"), dataset, prepareOverviewOptions(options));
        }
};

// Connect Time Over Time
function refreshConnectTimeOverTime(fixTimestamps) {
    var infos = connectTimeOverTimeInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyConnectTimeOverTime");
        return;
    }
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotConnectTimeOverTime"))) {
        infos.createGraph();
    }else {
        var choiceContainer = $("#choicesConnectTimeOverTime");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotConnectTimeOverTime", "#overviewConnectTimeOverTime");
        $('#footerConnectTimeOverTime .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var responseTimePercentilesOverTimeInfos = {
        data: {"result": {"minY": 9.0, "minX": 1.79647158E12, "maxY": 7815.0, "series": [{"data": [[1.79647164E12, 1789.0], [1.79647158E12, 7815.0]], "isOverall": false, "label": "Max", "isController": false}, {"data": [[1.79647164E12, 9.0], [1.79647158E12, 9.0]], "isOverall": false, "label": "Min", "isController": false}, {"data": [[1.79647164E12, 454.0], [1.79647158E12, 430.0]], "isOverall": false, "label": "90th percentile", "isController": false}, {"data": [[1.79647164E12, 925.0], [1.79647158E12, 880.9900000000016]], "isOverall": false, "label": "99th percentile", "isController": false}, {"data": [[1.79647164E12, 121.0], [1.79647158E12, 126.0]], "isOverall": false, "label": "Median", "isController": false}, {"data": [[1.79647164E12, 616.0], [1.79647158E12, 560.0]], "isOverall": false, "label": "95th percentile", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 60000, "maxX": 1.79647164E12, "title": "Response Time Percentiles Over Time (successful requests only)"}},
        getOptions: function() {
            return {
                series: {
                    lines: {
                        show: true,
                        fill: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Response Time in ms",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: '#legendResponseTimePercentilesOverTime'
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s : at %x Response time was %y ms"
                }
            };
        },
        createGraph: function () {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesResponseTimePercentilesOverTime"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotResponseTimePercentilesOverTime"), dataset, options);
            // setup overview
            $.plot($("#overviewResponseTimePercentilesOverTime"), dataset, prepareOverviewOptions(options));
        }
};

// Response Time Percentiles Over Time
function refreshResponseTimePercentilesOverTime(fixTimestamps) {
    var infos = responseTimePercentilesOverTimeInfos;
    prepareSeries(infos.data);
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotResponseTimePercentilesOverTime"))) {
        infos.createGraph();
    }else {
        var choiceContainer = $("#choicesResponseTimePercentilesOverTime");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotResponseTimePercentilesOverTime", "#overviewResponseTimePercentilesOverTime");
        $('#footerResponseTimePercentilesOverTime .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};


var responseTimeVsRequestInfos = {
    data: {"result": {"minY": 30.0, "minX": 34.0, "maxY": 926.0, "series": [{"data": [[539.0, 311.0], [623.0, 157.0], [629.0, 264.0], [648.0, 138.5], [671.0, 171.0], [679.0, 287.0], [718.0, 203.5], [706.0, 220.5], [714.0, 30.0], [753.0, 196.0], [744.0, 182.5], [759.0, 177.0], [789.0, 186.0], [814.0, 146.5], [845.0, 126.0], [850.0, 179.0], [855.0, 167.0], [878.0, 118.5], [916.0, 110.0], [926.0, 171.5], [897.0, 157.0], [939.0, 118.0], [957.0, 77.0], [950.0, 151.5], [945.0, 121.0], [979.0, 139.0], [960.0, 102.0], [975.0, 132.0], [977.0, 161.0], [969.0, 129.0], [1009.0, 148.0], [992.0, 87.0], [1042.0, 120.5], [1058.0, 143.0], [1079.0, 158.0], [1051.0, 136.0], [1081.0, 118.0], [1035.0, 106.0], [1031.0, 138.0], [1064.0, 92.5], [1102.0, 119.0], [1119.0, 137.0], [1116.0, 150.0], [1151.0, 71.0], [1158.0, 139.0], [1157.0, 126.0], [1161.0, 63.0], [1223.0, 127.0], [1268.0, 86.5], [1330.0, 117.0], [1291.0, 121.0], [1323.0, 125.0], [1338.0, 115.0], [1335.0, 105.0], [1354.0, 116.0], [1434.0, 104.0], [34.0, 681.0], [216.0, 926.0], [281.0, 478.0], [288.0, 618.0], [396.0, 391.0], [443.0, 371.0], [449.0, 364.0]], "isOverall": false, "label": "Successes", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 1000, "maxX": 1434.0, "title": "Response Time Vs Request"}},
    getOptions: function() {
        return {
            series: {
                lines: {
                    show: false
                },
                points: {
                    show: true
                }
            },
            xaxis: {
                axisLabel: "Global number of requests per second",
                axisLabelUseCanvas: true,
                axisLabelFontSizePixels: 12,
                axisLabelFontFamily: 'Verdana, Arial',
                axisLabelPadding: 20,
            },
            yaxis: {
                axisLabel: "Median Response Time in ms",
                axisLabelUseCanvas: true,
                axisLabelFontSizePixels: 12,
                axisLabelFontFamily: 'Verdana, Arial',
                axisLabelPadding: 20,
            },
            legend: {
                noColumns: 2,
                show: true,
                container: '#legendResponseTimeVsRequest'
            },
            selection: {
                mode: 'xy'
            },
            grid: {
                hoverable: true // IMPORTANT! this is needed for tooltip to work
            },
            tooltip: true,
            tooltipOpts: {
                content: "%s : Median response time at %x req/s was %y ms"
            },
            colors: ["#9ACD32", "#FF6347"]
        };
    },
    createGraph: function () {
        var data = this.data;
        var dataset = prepareData(data.result.series, $("#choicesResponseTimeVsRequest"));
        var options = this.getOptions();
        prepareOptions(options, data);
        $.plot($("#flotResponseTimeVsRequest"), dataset, options);
        // setup overview
        $.plot($("#overviewResponseTimeVsRequest"), dataset, prepareOverviewOptions(options));

    }
};

// Response Time vs Request
function refreshResponseTimeVsRequest() {
    var infos = responseTimeVsRequestInfos;
    prepareSeries(infos.data);
    if (isGraph($("#flotResponseTimeVsRequest"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesResponseTimeVsRequest");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotResponseTimeVsRequest", "#overviewResponseTimeVsRequest");
        $('#footerResponseRimeVsRequest .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};


var latenciesVsRequestInfos = {
    data: {"result": {"minY": 30.0, "minX": 34.0, "maxY": 926.0, "series": [{"data": [[539.0, 311.0], [623.0, 157.0], [629.0, 264.0], [648.0, 138.5], [671.0, 171.0], [679.0, 287.0], [718.0, 203.5], [706.0, 220.5], [714.0, 30.0], [753.0, 196.0], [744.0, 182.0], [759.0, 177.0], [789.0, 186.0], [814.0, 146.5], [845.0, 126.0], [850.0, 179.0], [855.0, 167.0], [878.0, 118.5], [916.0, 110.0], [926.0, 171.5], [897.0, 157.0], [939.0, 118.0], [957.0, 77.0], [950.0, 151.5], [945.0, 121.0], [979.0, 138.0], [960.0, 102.0], [975.0, 132.0], [977.0, 161.0], [969.0, 129.0], [1009.0, 148.0], [992.0, 87.0], [1042.0, 120.5], [1058.0, 143.0], [1079.0, 158.0], [1051.0, 136.0], [1081.0, 118.0], [1035.0, 106.0], [1031.0, 138.0], [1064.0, 92.5], [1102.0, 119.0], [1119.0, 137.0], [1116.0, 150.0], [1151.0, 71.0], [1158.0, 138.0], [1157.0, 125.0], [1161.0, 63.0], [1223.0, 127.0], [1268.0, 86.0], [1330.0, 117.0], [1291.0, 121.0], [1323.0, 125.0], [1338.0, 115.0], [1335.0, 104.0], [1354.0, 116.0], [1434.0, 104.0], [34.0, 681.0], [216.0, 926.0], [281.0, 478.0], [288.0, 618.0], [396.0, 391.0], [443.0, 371.0], [449.0, 364.0]], "isOverall": false, "label": "Successes", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 1000, "maxX": 1434.0, "title": "Latencies Vs Request"}},
    getOptions: function() {
        return{
            series: {
                lines: {
                    show: false
                },
                points: {
                    show: true
                }
            },
            xaxis: {
                axisLabel: "Global number of requests per second",
                axisLabelUseCanvas: true,
                axisLabelFontSizePixels: 12,
                axisLabelFontFamily: 'Verdana, Arial',
                axisLabelPadding: 20,
            },
            yaxis: {
                axisLabel: "Median Latency in ms",
                axisLabelUseCanvas: true,
                axisLabelFontSizePixels: 12,
                axisLabelFontFamily: 'Verdana, Arial',
                axisLabelPadding: 20,
            },
            legend: { noColumns: 2,show: true, container: '#legendLatencyVsRequest' },
            selection: {
                mode: 'xy'
            },
            grid: {
                hoverable: true // IMPORTANT! this is needed for tooltip to work
            },
            tooltip: true,
            tooltipOpts: {
                content: "%s : Median Latency time at %x req/s was %y ms"
            },
            colors: ["#9ACD32", "#FF6347"]
        };
    },
    createGraph: function () {
        var data = this.data;
        var dataset = prepareData(data.result.series, $("#choicesLatencyVsRequest"));
        var options = this.getOptions();
        prepareOptions(options, data);
        $.plot($("#flotLatenciesVsRequest"), dataset, options);
        // setup overview
        $.plot($("#overviewLatenciesVsRequest"), dataset, prepareOverviewOptions(options));
    }
};

// Latencies vs Request
function refreshLatenciesVsRequest() {
        var infos = latenciesVsRequestInfos;
        prepareSeries(infos.data);
        if(isGraph($("#flotLatenciesVsRequest"))){
            infos.createGraph();
        }else{
            var choiceContainer = $("#choicesLatencyVsRequest");
            createLegend(choiceContainer, infos);
            infos.createGraph();
            setGraphZoomable("#flotLatenciesVsRequest", "#overviewLatenciesVsRequest");
            $('#footerLatenciesVsRequest .legendColorBox > div').each(function(i){
                $(this).clone().prependTo(choiceContainer.find("li").eq(i));
            });
        }
};

var hitsPerSecondInfos = {
        data: {"result": {"minY": 407.78333333333336, "minX": 1.79647158E12, "maxY": 592.2166666666667, "series": [{"data": [[1.79647164E12, 407.78333333333336], [1.79647158E12, 592.2166666666667]], "isOverall": false, "label": "hitsPerSecond", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 60000, "maxX": 1.79647164E12, "title": "Hits Per Second"}},
        getOptions: function() {
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Number of hits / sec",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: "#legendHitsPerSecond"
                },
                selection: {
                    mode : 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s at %x was %y.2 hits/sec"
                }
            };
        },
        createGraph: function createGraph() {
            var data = this.data;
            var dataset = prepareData(data.result.series, $("#choicesHitsPerSecond"));
            var options = this.getOptions();
            prepareOptions(options, data);
            $.plot($("#flotHitsPerSecond"), dataset, options);
            // setup overview
            $.plot($("#overviewHitsPerSecond"), dataset, prepareOverviewOptions(options));
        }
};

// Hits per second
function refreshHitsPerSecond(fixTimestamps) {
    var infos = hitsPerSecondInfos;
    prepareSeries(infos.data);
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if (isGraph($("#flotHitsPerSecond"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesHitsPerSecond");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotHitsPerSecond", "#overviewHitsPerSecond");
        $('#footerHitsPerSecond .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
}

var codesPerSecondInfos = {
        data: {"result": {"minY": 411.1, "minX": 1.79647158E12, "maxY": 588.9, "series": [{"data": [[1.79647164E12, 411.1], [1.79647158E12, 588.9]], "isOverall": false, "label": "200", "isController": false}], "supportsControllersDiscrimination": false, "granularity": 60000, "maxX": 1.79647164E12, "title": "Codes Per Second"}},
        getOptions: function(){
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Number of responses / sec",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: "#legendCodesPerSecond"
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "Number of Response Codes %s at %x was %y.2 responses / sec"
                }
            };
        },
    createGraph: function() {
        var data = this.data;
        var dataset = prepareData(data.result.series, $("#choicesCodesPerSecond"));
        var options = this.getOptions();
        prepareOptions(options, data);
        $.plot($("#flotCodesPerSecond"), dataset, options);
        // setup overview
        $.plot($("#overviewCodesPerSecond"), dataset, prepareOverviewOptions(options));
    }
};

// Codes per second
function refreshCodesPerSecond(fixTimestamps) {
    var infos = codesPerSecondInfos;
    prepareSeries(infos.data);
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotCodesPerSecond"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesCodesPerSecond");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotCodesPerSecond", "#overviewCodesPerSecond");
        $('#footerCodesPerSecond .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var transactionsPerSecondInfos = {
        data: {"result": {"minY": 411.1, "minX": 1.79647158E12, "maxY": 588.9, "series": [{"data": [[1.79647164E12, 411.1], [1.79647158E12, 588.9]], "isOverall": false, "label": "POST /user/findById-success", "isController": false}], "supportsControllersDiscrimination": true, "granularity": 60000, "maxX": 1.79647164E12, "title": "Transactions Per Second"}},
        getOptions: function(){
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Number of transactions / sec",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: "#legendTransactionsPerSecond"
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s at %x was %y transactions / sec"
                }
            };
        },
    createGraph: function () {
        var data = this.data;
        var dataset = prepareData(data.result.series, $("#choicesTransactionsPerSecond"));
        var options = this.getOptions();
        prepareOptions(options, data);
        $.plot($("#flotTransactionsPerSecond"), dataset, options);
        // setup overview
        $.plot($("#overviewTransactionsPerSecond"), dataset, prepareOverviewOptions(options));
    }
};

// Transactions per second
function refreshTransactionsPerSecond(fixTimestamps) {
    var infos = transactionsPerSecondInfos;
    prepareSeries(infos.data);
    if(infos.data.result.series.length == 0) {
        setEmptyGraph("#bodyTransactionsPerSecond");
        return;
    }
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotTransactionsPerSecond"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesTransactionsPerSecond");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotTransactionsPerSecond", "#overviewTransactionsPerSecond");
        $('#footerTransactionsPerSecond .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

var totalTPSInfos = {
        data: {"result": {"minY": 411.1, "minX": 1.79647158E12, "maxY": 588.9, "series": [{"data": [[1.79647164E12, 411.1], [1.79647158E12, 588.9]], "isOverall": false, "label": "Transaction-success", "isController": false}, {"data": [], "isOverall": false, "label": "Transaction-failure", "isController": false}], "supportsControllersDiscrimination": true, "granularity": 60000, "maxX": 1.79647164E12, "title": "Total Transactions Per Second"}},
        getOptions: function(){
            return {
                series: {
                    lines: {
                        show: true
                    },
                    points: {
                        show: true
                    }
                },
                xaxis: {
                    mode: "time",
                    timeformat: getTimeFormat(this.data.result.granularity),
                    axisLabel: getElapsedTimeLabel(this.data.result.granularity),
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20,
                },
                yaxis: {
                    axisLabel: "Number of transactions / sec",
                    axisLabelUseCanvas: true,
                    axisLabelFontSizePixels: 12,
                    axisLabelFontFamily: 'Verdana, Arial',
                    axisLabelPadding: 20
                },
                legend: {
                    noColumns: 2,
                    show: true,
                    container: "#legendTotalTPS"
                },
                selection: {
                    mode: 'xy'
                },
                grid: {
                    hoverable: true // IMPORTANT! this is needed for tooltip to
                                    // work
                },
                tooltip: true,
                tooltipOpts: {
                    content: "%s at %x was %y transactions / sec"
                },
                colors: ["#9ACD32", "#FF6347"]
            };
        },
    createGraph: function () {
        var data = this.data;
        var dataset = prepareData(data.result.series, $("#choicesTotalTPS"));
        var options = this.getOptions();
        prepareOptions(options, data);
        $.plot($("#flotTotalTPS"), dataset, options);
        // setup overview
        $.plot($("#overviewTotalTPS"), dataset, prepareOverviewOptions(options));
    }
};

// Total Transactions per second
function refreshTotalTPS(fixTimestamps) {
    var infos = totalTPSInfos;
    // We want to ignore seriesFilter
    prepareSeries(infos.data, false, true);
    if(fixTimestamps) {
        fixTimeStamps(infos.data.result.series, 28800000);
    }
    if(isGraph($("#flotTotalTPS"))){
        infos.createGraph();
    }else{
        var choiceContainer = $("#choicesTotalTPS");
        createLegend(choiceContainer, infos);
        infos.createGraph();
        setGraphZoomable("#flotTotalTPS", "#overviewTotalTPS");
        $('#footerTotalTPS .legendColorBox > div').each(function(i){
            $(this).clone().prependTo(choiceContainer.find("li").eq(i));
        });
    }
};

// Collapse the graph matching the specified DOM element depending the collapsed
// status
function collapse(elem, collapsed){
    if(collapsed){
        $(elem).parent().find(".fa-chevron-up").removeClass("fa-chevron-up").addClass("fa-chevron-down");
    } else {
        $(elem).parent().find(".fa-chevron-down").removeClass("fa-chevron-down").addClass("fa-chevron-up");
        if (elem.id == "bodyBytesThroughputOverTime") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshBytesThroughputOverTime(true);
            }
            document.location.href="#bytesThroughputOverTime";
        } else if (elem.id == "bodyLatenciesOverTime") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshLatenciesOverTime(true);
            }
            document.location.href="#latenciesOverTime";
        } else if (elem.id == "bodyCustomGraph") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshCustomGraph(true);
            }
            document.location.href="#responseCustomGraph";
        } else if (elem.id == "bodyConnectTimeOverTime") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshConnectTimeOverTime(true);
            }
            document.location.href="#connectTimeOverTime";
        } else if (elem.id == "bodyResponseTimePercentilesOverTime") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshResponseTimePercentilesOverTime(true);
            }
            document.location.href="#responseTimePercentilesOverTime";
        } else if (elem.id == "bodyResponseTimeDistribution") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshResponseTimeDistribution();
            }
            document.location.href="#responseTimeDistribution" ;
        } else if (elem.id == "bodySyntheticResponseTimeDistribution") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshSyntheticResponseTimeDistribution();
            }
            document.location.href="#syntheticResponseTimeDistribution" ;
        } else if (elem.id == "bodyActiveThreadsOverTime") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshActiveThreadsOverTime(true);
            }
            document.location.href="#activeThreadsOverTime";
        } else if (elem.id == "bodyTimeVsThreads") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshTimeVsThreads();
            }
            document.location.href="#timeVsThreads" ;
        } else if (elem.id == "bodyCodesPerSecond") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshCodesPerSecond(true);
            }
            document.location.href="#codesPerSecond";
        } else if (elem.id == "bodyTransactionsPerSecond") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshTransactionsPerSecond(true);
            }
            document.location.href="#transactionsPerSecond";
        } else if (elem.id == "bodyTotalTPS") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshTotalTPS(true);
            }
            document.location.href="#totalTPS";
        } else if (elem.id == "bodyResponseTimeVsRequest") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshResponseTimeVsRequest();
            }
            document.location.href="#responseTimeVsRequest";
        } else if (elem.id == "bodyLatenciesVsRequest") {
            if (isGraph($(elem).find('.flot-chart-content')) == false) {
                refreshLatenciesVsRequest();
            }
            document.location.href="#latencyVsRequest";
        }
    }
}

/*
 * Activates or deactivates all series of the specified graph (represented by id parameter)
 * depending on checked argument.
 */
function toggleAll(id, checked){
    var placeholder = document.getElementById(id);

    var cases = $(placeholder).find(':checkbox');
    cases.prop('checked', checked);
    $(cases).parent().children().children().toggleClass("legend-disabled", !checked);

    var choiceContainer;
    if ( id == "choicesBytesThroughputOverTime"){
        choiceContainer = $("#choicesBytesThroughputOverTime");
        refreshBytesThroughputOverTime(false);
    } else if(id == "choicesResponseTimesOverTime"){
        choiceContainer = $("#choicesResponseTimesOverTime");
        refreshResponseTimeOverTime(false);
    }else if(id == "choicesResponseCustomGraph"){
        choiceContainer = $("#choicesResponseCustomGraph");
        refreshCustomGraph(false);
    } else if ( id == "choicesLatenciesOverTime"){
        choiceContainer = $("#choicesLatenciesOverTime");
        refreshLatenciesOverTime(false);
    } else if ( id == "choicesConnectTimeOverTime"){
        choiceContainer = $("#choicesConnectTimeOverTime");
        refreshConnectTimeOverTime(false);
    } else if ( id == "choicesResponseTimePercentilesOverTime"){
        choiceContainer = $("#choicesResponseTimePercentilesOverTime");
        refreshResponseTimePercentilesOverTime(false);
    } else if ( id == "choicesResponseTimePercentiles"){
        choiceContainer = $("#choicesResponseTimePercentiles");
        refreshResponseTimePercentiles();
    } else if(id == "choicesActiveThreadsOverTime"){
        choiceContainer = $("#choicesActiveThreadsOverTime");
        refreshActiveThreadsOverTime(false);
    } else if ( id == "choicesTimeVsThreads"){
        choiceContainer = $("#choicesTimeVsThreads");
        refreshTimeVsThreads();
    } else if ( id == "choicesSyntheticResponseTimeDistribution"){
        choiceContainer = $("#choicesSyntheticResponseTimeDistribution");
        refreshSyntheticResponseTimeDistribution();
    } else if ( id == "choicesResponseTimeDistribution"){
        choiceContainer = $("#choicesResponseTimeDistribution");
        refreshResponseTimeDistribution();
    } else if ( id == "choicesHitsPerSecond"){
        choiceContainer = $("#choicesHitsPerSecond");
        refreshHitsPerSecond(false);
    } else if(id == "choicesCodesPerSecond"){
        choiceContainer = $("#choicesCodesPerSecond");
        refreshCodesPerSecond(false);
    } else if ( id == "choicesTransactionsPerSecond"){
        choiceContainer = $("#choicesTransactionsPerSecond");
        refreshTransactionsPerSecond(false);
    } else if ( id == "choicesTotalTPS"){
        choiceContainer = $("#choicesTotalTPS");
        refreshTotalTPS(false);
    } else if ( id == "choicesResponseTimeVsRequest"){
        choiceContainer = $("#choicesResponseTimeVsRequest");
        refreshResponseTimeVsRequest();
    } else if ( id == "choicesLatencyVsRequest"){
        choiceContainer = $("#choicesLatencyVsRequest");
        refreshLatenciesVsRequest();
    }
    var color = checked ? "black" : "#818181";
    if(choiceContainer != null) {
        choiceContainer.find("label").each(function(){
            this.style.color = color;
        });
    }
}

