<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>鎵╁睍妯″潡</h1>
        <p>鏍峰搧閫佹銆佺數瀛愯褰曟湰銆佺鐮旀椿鍔ㄣ€佸叏鏅睍绀恒€佹暟鎹鎺ヤ笌閮ㄧ讲鏀拺銆?</p>
      </div>
    </div>

    <div class="lab-grid" style="grid-template-columns: repeat(3, minmax(0, 1fr))">
      <el-card
        v-for="item in ['鏍峰搧閫佹', '鐢靛瓙璁板綍鏈?', '绉戠爺娲诲姩', '鍏ㄦ櫙灞曠ず', '鏁版嵁瀵规帴', '閮ㄧ讲鏀拺']"
        :key="item"
        shadow="never"
      >
        <h3>{{ item }}</h3>
        <p>杞婚噺鍏ュ彛涓庝唬琛ㄦ€у垪琛紝淇濈暀鍚庣画鎵╁睍杈圭晫銆?</p>
      </el-card>
    </div>
  </div>
</template>
