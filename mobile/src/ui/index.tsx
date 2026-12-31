import type { ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
  type TextInputProps,
} from 'react-native';

export const colors = {
  primary: '#1f6f4a',
  danger: '#b3261e',
  muted: '#5f6b66',
  bg: '#f4f6f5',
  card: '#ffffff',
};

export function Screen(props: {
  children: ReactNode;
  loading?: boolean;
  error?: string | null;
  onRefresh?: () => void;
  scrollEnabled?: boolean;
}) {
  return (
    <ScrollView
      style={{ backgroundColor: colors.bg }}
      contentContainerStyle={styles.screen}
      keyboardShouldPersistTaps="handled"
      scrollEnabled={props.scrollEnabled}
      refreshControl={
        props.onRefresh && (
          <RefreshControl refreshing={!!props.loading} onRefresh={props.onRefresh} />
        )
      }
    >
      {props.error ? (
        <Text accessibilityRole="alert" style={styles.error}>
          {props.error}
        </Text>
      ) : null}
      {props.loading && !props.onRefresh ? <ActivityIndicator color={colors.primary} /> : null}
      {props.children}
    </ScrollView>
  );
}

export function Card({ children, onPress }: { children: ReactNode; onPress?: () => void }) {
  return (
    <Pressable
      disabled={!onPress}
      onPress={onPress}
      accessibilityRole={onPress ? 'button' : undefined}
      style={({ pressed }) => [styles.card, pressed && { opacity: 0.7 }]}
    >
      {children}
    </Pressable>
  );
}

export function Button(props: {
  title: string;
  onPress: () => void;
  disabled?: boolean;
  variant?: 'primary' | 'secondary' | 'danger';
}) {
  const variant = props.variant ?? 'primary';
  const color = variant === 'danger' ? colors.danger : colors.primary;
  const filled = variant === 'primary';
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled: !!props.disabled }}
      disabled={props.disabled}
      onPress={props.onPress}
      style={({ pressed }) => [
        styles.button,
        { borderColor: color, backgroundColor: filled ? color : 'transparent' },
        (props.disabled || pressed) && { opacity: 0.5 },
      ]}
    >
      <Text style={[styles.buttonText, { color: filled ? '#fff' : color }]}>{props.title}</Text>
    </Pressable>
  );
}

export const Title = ({ children }: { children: ReactNode }) => (
  <Text style={styles.title}>{children}</Text>
);
export const Body = ({ children }: { children: ReactNode }) => (
  <Text style={styles.body}>{children}</Text>
);
export const Muted = ({ children }: { children: ReactNode }) => (
  <Text style={styles.muted}>{children}</Text>
);
export const Row = ({ children }: { children: ReactNode }) => (
  <View style={styles.row}>{children}</View>
);
export const Input = (props: TextInputProps) => (
  <TextInput {...props} style={[styles.input, props.multiline && { minHeight: 100 }]} />
);

const styles = StyleSheet.create({
  screen: { padding: 16, gap: 12 },
  card: { backgroundColor: colors.card, borderRadius: 12, padding: 14, gap: 6 },
  button: { borderWidth: 1, borderRadius: 10, padding: 14, alignItems: 'center' },
  buttonText: { fontSize: 16, fontWeight: '600' },
  title: { fontSize: 18, fontWeight: '700' },
  body: { fontSize: 16 },
  muted: { fontSize: 14, color: colors.muted },
  row: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, alignItems: 'center' },
  error: { color: colors.danger, fontSize: 15 },
  input: {
    backgroundColor: colors.card,
    borderRadius: 10,
    padding: 12,
    fontSize: 16,
    textAlignVertical: 'top',
  },
});
