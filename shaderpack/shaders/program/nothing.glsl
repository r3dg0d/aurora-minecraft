// The vanilla sky, sun and moon are replaced by the pack's own.
#ifdef VSH
void main() { gl_Position = vec4(-10.0, -10.0, -10.0, 1.0); }
#else
void main() { discard; }
#endif
