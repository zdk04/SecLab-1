import type { Config } from 'tailwindcss'
import daisyui from "daisyui";
import plugin from "@tailwindcss/typography";
import aspectRatio from '@tailwindcss/aspect-ratio';



export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {},
  },
  plugins: [
      daisyui,
      plugin,
      aspectRatio
     
      
  ],
  daisyui:{
    themes:['night']
  }
} satisfies Config

