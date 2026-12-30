#include <stddef.h>
#include "snes/dma.h"
#include "snes/dsp.h"
#define OFF(type, field, expect) _Static_assert(offsetof(type, field)==expect, #type "." #field)
#define REL(type,field,base,expect) _Static_assert(offsetof(type, field)-offsetof(type,base)==expect, #type "." #field)
_Static_assert(sizeof(DmaChannel)==22, "DMA channel size");
OFF(DmaChannel,offIndex,21);OFF(Dma,channel,8);REL(Dma,hdmaTimer,channel,176);REL(Dma,dmaTimer,channel,180);REL(Dma,dmaBusy,channel,184);
_Static_assert(sizeof(Dma)-offsetof(Dma,channel)==192, "serialized DMA size");
_Static_assert(sizeof(DspChannel)==86, "DSP channel size");
OFF(DspChannel,pitchModulation,4);OFF(DspChannel,decodeBuffer,6);OFF(DspChannel,srcn,44);OFF(DspChannel,decodeOffset,46);OFF(DspChannel,previousFlags,48);OFF(DspChannel,old,50);OFF(DspChannel,useNoise,54);OFF(DspChannel,adsrRates,56);OFF(DspChannel,adsrState,66);OFF(DspChannel,sustainLevel,68);OFF(DspChannel,directGain,72);OFF(DspChannel,gainValue,74);OFF(DspChannel,echoEnable,84);
OFF(Dsp,ram,8);REL(Dsp,channel,ram,128);REL(Dsp,masterVolumeR,ram,822);REL(Dsp,noiseSample,ram,824);REL(Dsp,firValues,ram,843);REL(Dsp,firBufferL,ram,852);REL(Dsp,sampleOffset,ram,3020);
_Static_assert(sizeof(Dsp)-offsetof(Dsp,ram)==3024, "serialized DSP size");
